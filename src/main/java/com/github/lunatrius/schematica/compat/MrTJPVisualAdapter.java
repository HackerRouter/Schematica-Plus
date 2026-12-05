package com.github.lunatrius.schematica.compat;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import com.github.lunatrius.schematica.api.ISchematicVisualAdapter;

final class MrTJPVisualAdapter implements ISchematicVisualAdapter {
    private static final String BASE = "mrtjp.core.block.InstancedBlockTile";

    @Override public String id() { return "mrtjp:instanced_tiles"; }

    @Override public String protocol() { return VisualAdapters.environmentProtocol(); }

    @Override public boolean supports(TileEntity tile) { return Reflect.is(tile, BASE); }

    @Override public boolean replacesDescriptionPacket(TileEntity tile) { return true; }

    @Override public NBTTagCompound capture(TileEntity tile) throws Exception {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("Class", VisualAdapters.typeName(tile));
        tag.setByteArray("Data", VisualStreams.writeMultipart(tile));
        return tag;
    }

    @Override public void restore(TileEntity tile, NBTTagCompound tag) throws Exception {
        if (!tag.getString("Class").equals(VisualAdapters.typeName(tile)) || !tag.hasKey("Data", 7)) return;
        VisualStreams.readMultipart(tile, tag.getByteArray("Data"));
        try {
            Reflect.call(tile, "markRender");
        } catch (NoSuchMethodException ignored) {}
    }
}
