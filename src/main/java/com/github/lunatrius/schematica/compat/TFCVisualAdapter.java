package com.github.lunatrius.schematica.compat;

import java.util.BitSet;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import com.github.lunatrius.schematica.api.ISchematicVisualAdapter;
import com.github.lunatrius.schematica.util.SchematicTransform;

final class TFCVisualAdapter implements ISchematicVisualAdapter {
    private static final String NETWORK_TILE = "com.bioxx.tfc.TileEntities.NetworkTileEntity";
    private static final String TE_DETAILED = "com.bioxx.tfc.TileEntities.TEDetailed";

    @Override public String id() { return "tfc:network_tile"; }

    @Override public String protocol() { return VisualAdapters.environmentProtocol(); }

    @Override public boolean supports(TileEntity tile) {
        return Reflect.is(tile, NETWORK_TILE);
    }

    @Override public boolean replacesDescriptionPacket(TileEntity tile) { return true; }

    @Override public NBTTagCompound capture(TileEntity tile) throws Exception {
        NBTTagCompound init = new NBTTagCompound();
        Reflect.call(tile, "createInitNBT", new Class<?>[] {NBTTagCompound.class}, init);
        if (init.hasNoTags()) return null;
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("Class", VisualAdapters.typeName(tile));
        tag.setTag("Init", init);
        return tag;
    }

    @Override public void restore(TileEntity tile, NBTTagCompound tag) throws Exception {
        if (!tag.getString("Class").equals(VisualAdapters.typeName(tile)) || !tag.hasKey("Init", 10)) return;
        Reflect.call(tile, "handleInitPacket", new Class<?>[] {NBTTagCompound.class}, tag.getCompoundTag("Init").copy());
    }

    @Override public boolean transformsNBT(TileEntity tile) {
        return Reflect.is(tile, TE_DETAILED);
    }

    @Override public void transformNBT(TileEntity tile, NBTTagCompound tag, char operation) {
        if (!Reflect.is(tile, TE_DETAILED) || !tag.hasKey("data", 7)) return;
        BitSet rotated = transformVoxels(fromBigEndianBytes(tag.getByteArray("data"), 512), operation);
        BitSet quads = computeQuads(rotated);
        tag.setByteArray("data", toBigEndianBytes(rotated));
        tag.setByteArray("quads", toBigEndianBytes(quads));
    }

    @Override public void transformPreview(TileEntity tile, char operation) throws Exception {
        if (!Reflect.is(tile, TE_DETAILED)) return;
        Object raw = Reflect.get(tile, "data");
        if (!(raw instanceof BitSet)) return;
        BitSet rotated = transformVoxels((BitSet) raw, operation);
        BitSet quads = computeQuads(rotated);
        Reflect.field(tile.getClass(), "data").set(tile, rotated);
        try {
            Reflect.field(tile.getClass(), "quads").set(tile, quads);
        } catch (NoSuchFieldException ignored) {}
    }

    static BitSet transformVoxels(BitSet source, char operation) {
        BitSet result = new BitSet(512);
        for (int x = 0; x < 8; x++) {
            for (int z = 0; z < 8; z++) {
                for (int y = 0; y < 8; y++) {
                    if (!source.get((x * 8 + z) * 8 + y)) continue;
                    double[] moved = SchematicTransform.point(operation, x, y, z, 7, 7, 7);
                    int nx = (int) Math.round(moved[0]);
                    int ny = (int) Math.round(moved[1]);
                    int nz = (int) Math.round(moved[2]);
                    if (nx >= 0 && nx < 8 && ny >= 0 && ny < 8 && nz >= 0 && nz < 8) {
                        result.set((nx * 8 + nz) * 8 + ny);
                    }
                }
            }
        }
        return result;
    }

    static BitSet computeQuads(BitSet voxels) {
        BitSet quads = new BitSet(8);
        for (int x = 0; x < 8; x++) {
            for (int z = 0; z < 8; z++) {
                for (int y = 0; y < 8; y++) {
                    if (!voxels.get((x * 8 + z) * 8 + y)) {
                        int qx = x >= 4 ? 1 : 0;
                        int qy = y >= 4 ? 1 : 0;
                        int qz = z >= 4 ? 1 : 0;
                        quads.set((qx * 2 + qz) * 2 + qy);
                    }
                }
            }
        }
        return quads;
    }

    static BitSet fromBigEndianBytes(byte[] bytes, int size) {
        BitSet bits = new BitSet(size);
        for (int i = 0; i < bytes.length * 8 && i < size; i++) {
            if ((bytes[bytes.length - i / 8 - 1] & (1 << (i % 8))) != 0) {
                bits.set(i);
            }
        }
        return bits;
    }

    static byte[] toBigEndianBytes(BitSet bits) {
        byte[] bytes = new byte[bits.length() / 8 + 1];
        for (int i = 0; i < bits.length(); i++) {
            if (bits.get(i)) {
                bytes[bytes.length - i / 8 - 1] |= 1 << (i % 8);
            }
        }
        return bytes;
    }
}
