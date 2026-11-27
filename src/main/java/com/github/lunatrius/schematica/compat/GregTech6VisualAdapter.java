package com.github.lunatrius.schematica.compat;

import java.lang.reflect.Array;
import java.lang.reflect.Field;

import com.google.common.io.ByteArrayDataInput;
import com.google.common.io.ByteArrayDataOutput;
import com.google.common.io.ByteStreams;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.util.ForgeDirection;

import com.github.lunatrius.schematica.api.ISchematicVisualAdapter;
import com.github.lunatrius.schematica.util.SchematicTransform;

final class GregTech6VisualAdapter implements ISchematicVisualAdapter {
    private static final String SYNC_BASE = "gregapi.tileentity.base.TileEntityBase03TicksAndSync";
    private static final String COVERS_BASE = "gregapi.tileentity.base.TileEntityBase06Covers";
    private static final String FACING_SINGLE = "gregapi.tileentity.base.TileEntityBase09FacingSingle";
    private static final String FACING_DOUBLE = "gregapi.tileentity.base.TileEntityBase10FacingDouble";
    private static final String CONNECTOR = "gregapi.tileentity.connectors.TileEntityBase09Connector";
    private static final String PACKET_COORDS = "gregapi.network.packets.PacketCoordinates";
    private static final String NETWORK_HANDLER = "gregapi.network.INetworkHandler";

    private static final String[][] COVER_GROUPS = {
        {"a", "b", "c", "d", "e", "f"},
        {"g", "h", "i", "j", "k", "l"},
        {"0", "1", "2", "3", "4", "5"},
        {"m", "n", "o", "p", "q", "r"},
        {"s", "t", "u", "v", "w", "x"}
    };

    private static final String[] COVER_ARRAYS = {
        "mIDs", "mMetas", "mValues", "mVisuals", "mNBTs", "mBehaviours"
    };

    @Override public String id() { return "gregtech6:multitile"; }

    @Override public String protocol() { return VisualAdapters.environmentProtocol(); }

    @Override public boolean supports(TileEntity tile) {
        return Reflect.is(tile, SYNC_BASE);
    }

    @Override public boolean replacesDescriptionPacket(TileEntity tile) { return true; }

    @Override public NBTTagCompound capture(TileEntity tile) throws Exception {
        Object packet = Reflect.call(tile, "getClientDataPacket", new Class<?>[] {boolean.class}, true);
        if (packet == null || !Reflect.is(packet, PACKET_COORDS)) return null;
        ByteArrayDataOutput out = ByteStreams.newDataOutput();
        Reflect.call(packet, "encode2", new Class<?>[] {ByteArrayDataOutput.class}, out);
        byte[] data = out.toByteArray();
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("Class", VisualAdapters.typeName(tile));
        tag.setString("PacketClass", packet.getClass().getName());
        tag.setByteArray("Data", data);
        return tag;
    }

    @Override public void restore(TileEntity tile, NBTTagCompound tag) throws Exception {
        if (!tag.getString("Class").equals(VisualAdapters.typeName(tile))
            || !tag.hasKey("PacketClass", 8)
            || !tag.hasKey("Data", 7)) return;
        Class<?> packetType = Class.forName(tag.getString("PacketClass"));
        Object decoder = packetType.getConstructor(int.class).newInstance(0);
        ByteArrayDataInput in = ByteStreams.newDataInput(tag.getByteArray("Data"));
        Object decoded = Reflect.call(decoder, "decode2",
            new Class<?>[] {int.class, int.class, int.class, ByteArrayDataInput.class},
            tile.xCoord, tile.yCoord, tile.zCoord, in);
        if (decoded == null) return;
        Class<?> handlerType = Class.forName(NETWORK_HANDLER);
        Reflect.call(decoded, "process", new Class<?>[] {IBlockAccess.class, handlerType}, tile.getWorldObj(), null);
    }

    @Override public boolean transformsNBT(TileEntity tile) {
        return Reflect.is(tile, COVERS_BASE)
            || Reflect.is(tile, FACING_SINGLE)
            || Reflect.is(tile, FACING_DOUBLE)
            || Reflect.is(tile, CONNECTOR);
    }

    @Override public void transformNBT(TileEntity tile, NBTTagCompound tag, char operation) {
        transformFacingKey(tag, "gt.facing", operation);
        transformFacingKey(tag, "gt.facing.2nd", operation);
        if (tag.hasKey("gt.connection", 99)) {
            int mask = tag.getByte("gt.connection") & 63;
            tag.setByte("gt.connection", (byte) (SchematicTransform.sideMask(operation, mask) & 63));
        }
        if (tag.hasKey("gt.covers", 10)) {
            transformCoversNBT(tag.getCompoundTag("gt.covers"), operation);
        }
    }

    @Override public void transformPreview(TileEntity tile, char operation) throws Exception {
        if (Reflect.is(tile, FACING_SINGLE)) {
            transformFacingField(tile, "mFacing", operation);
        }
        if (Reflect.is(tile, FACING_DOUBLE)) {
            transformFacingField(tile, "mSecondFacing", operation);
        }
        if (Reflect.is(tile, CONNECTOR)) {
            Field field = Reflect.field(tile.getClass(), "mConnections");
            int mask = ((Number) field.get(tile)).intValue() & 63;
            field.setByte(tile, (byte) (SchematicTransform.sideMask(operation, mask) & 63));
        }
        if (Reflect.is(tile, COVERS_BASE)) {
            Object covers = Reflect.get(tile, "mCovers");
            if (covers != null) {
                for (String arrayName : COVER_ARRAYS) {
                    try {
                        Object array = Reflect.get(covers, arrayName);
                        if (array != null && array.getClass().isArray() && Array.getLength(array) == 6) {
                            SchematicTransform.sides(operation, array);
                        }
                    } catch (NoSuchFieldException ignored) {}
                }
            }
        }
    }

    private static void transformFacingKey(NBTTagCompound tag, String key, char operation) {
        if (!tag.hasKey(key, 99)) return;
        int ord = tag.getByte(key) & 255;
        if (ord >= 6) return;
        ForgeDirection turned = SchematicTransform.direction(operation, ForgeDirection.getOrientation(ord));
        tag.setByte(key, (byte) turned.ordinal());
    }

    private static void transformFacingField(TileEntity tile, String fieldName, char operation) throws ReflectiveOperationException {
        Field field = Reflect.field(tile.getClass(), fieldName);
        int ord = ((Number) field.get(tile)).intValue() & 255;
        if (ord >= 6) return;
        ForgeDirection turned = SchematicTransform.direction(operation, ForgeDirection.getOrientation(ord));
        field.setByte(tile, (byte) turned.ordinal());
    }

    static void transformCoversNBT(NBTTagCompound covers, char operation) {
        for (String[] group : COVER_GROUPS) {
            NBTBase[] values = new NBTBase[6];
            for (int i = 0; i < 6; i++) {
                if (covers.hasKey(group[i])) {
                    values[i] = covers.getTag(group[i]).copy();
                    covers.removeTag(group[i]);
                }
            }
            for (int i = 0; i < 6; i++) {
                if (values[i] == null) continue;
                int target = SchematicTransform.direction(operation, ForgeDirection.getOrientation(i)).ordinal();
                covers.setTag(group[target], values[i]);
            }
        }
    }
}
