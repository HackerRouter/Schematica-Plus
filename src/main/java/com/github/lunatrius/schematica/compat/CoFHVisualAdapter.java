package com.github.lunatrius.schematica.compat;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.lang.reflect.Array;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import com.github.lunatrius.schematica.api.ISchematicVisualAdapter;
import com.github.lunatrius.schematica.util.SchematicTransform;

final class CoFHVisualAdapter implements ISchematicVisualAdapter {
    private static final String TILE_BASE = "cofh.core.block.TileCoFHBase";
    private static final String PACKET_HANDLER = "cofh.core.network.ITilePacketHandler";
    private static final String PACKET_BASE = "cofh.core.network.PacketCoFHBase";
    private static final String PACKET_TILE = "cofh.core.network.PacketTile";
    private static final String TD_BASE = "cofh.thermaldynamics.block.TileTDBase";

    @Override public String id() { return "cofh:tile_packet"; }

    @Override public String protocol() { return VisualAdapters.environmentProtocol(); }

    @Override public boolean supports(TileEntity tile) {
        return Reflect.is(tile, TILE_BASE) && Reflect.is(tile, PACKET_HANDLER);
    }

    @Override public boolean replacesDescriptionPacket(TileEntity tile) { return true; }

    @Override public NBTTagCompound capture(TileEntity tile) throws Exception {
        Object packet = Reflect.call(tile, "getPacket");
        if (packet == null) return null;
        Object out = Reflect.get(packet, "arrayout");
        if (!(out instanceof ByteArrayOutputStream)) return null;
        byte[] data = ((ByteArrayOutputStream) out).toByteArray();
        if (data.length < 12) return null;
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("Class", VisualAdapters.typeName(tile));
        tag.setByteArray("Data", data);
        return tag;
    }

    @Override public void restore(TileEntity tile, NBTTagCompound tag) throws Exception {
        if (!tag.getString("Class").equals(VisualAdapters.typeName(tile)) || !tag.hasKey("Data", 7)) return;
        byte[] data = tag.getByteArray("Data");
        if (data.length < 12) return;
        Class<?> baseType = Class.forName(PACKET_BASE);
        Class<?> tilePacketType = Class.forName(PACKET_TILE);
        Object packet = tilePacketType.getConstructor().newInstance();
        Reflect.field(packet.getClass(), "datain").set(packet, new DataInputStream(new ByteArrayInputStream(data)));
        Reflect.call(packet, "getInt");
        Reflect.call(packet, "getInt");
        Reflect.call(packet, "getInt");
        Reflect.call(tile, "handleTilePacket", new Class<?>[] {baseType, boolean.class}, packet, false);
    }

    @Override public void transformPreview(TileEntity tile, char operation) throws Exception {
        if (!Reflect.is(tile, TD_BASE)) return;
        Object neighbors = Reflect.get(tile, "neighborTypes");
        if (neighbors != null && neighbors.getClass().isArray() && Array.getLength(neighbors) == 6) {
            SchematicTransform.sides(operation, neighbors);
        }
        for (String fieldName : new String[] {"attachments", "covers"}) {
            try {
                Object items = Reflect.get(tile, fieldName);
                if (items == null || !items.getClass().isArray() || Array.getLength(items) != 6) continue;
                SchematicTransform.sides(operation, items);
                for (int side = 0; side < 6; side++) {
                    Object entry = Array.get(items, side);
                    if (entry == null) continue;
                    try {
                        java.lang.reflect.Field sideField = Reflect.field(entry.getClass(), "side");
                        if (sideField.getType() == byte.class) sideField.setByte(entry, (byte) side);
                        else if (sideField.getType() == int.class) sideField.setInt(entry, side);
                    } catch (ReflectiveOperationException ignoredSide) {}
                }
            } catch (NoSuchFieldException ignored) {}
        }
        try {
            Reflect.call(tile, "recalcFacadeMask");
        } catch (NoSuchMethodException ignored) {}
    }
}
