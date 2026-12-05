package com.github.lunatrius.schematica.compat;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import com.github.lunatrius.schematica.api.ISchematicVisualAdapter;

final class SonarVisualAdapter implements ISchematicVisualAdapter {
    private static final String SYNC_TILE = "sonar.core.network.utils.ISyncTile";
    private static final String SYNC_TYPE = "sonar.core.helpers.NBTHelper$SyncType";

    @Override public String id() { return "sonarcore:sync_tile"; }

    @Override public String protocol() { return VisualAdapters.environmentProtocol(); }

    @Override public boolean supports(TileEntity tile) {
        return Reflect.is(tile, SYNC_TILE);
    }

    @Override public boolean replacesDescriptionPacket(TileEntity tile) { return true; }

    @Override public NBTTagCompound capture(TileEntity tile) throws Exception {
        Class<?> syncTypeClass = Class.forName(SYNC_TYPE);
        Object syncEnum = syncTypeClass.getField("SYNC").get(null);
        NBTTagCompound sync = new NBTTagCompound();
        Reflect.call(tile, "writeData", new Class<?>[] {NBTTagCompound.class, syncTypeClass}, sync, syncEnum);
        if (sync.hasNoTags()) return null;
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("Class", VisualAdapters.typeName(tile));
        tag.setTag("Sync", sync);
        return tag;
    }

    @Override public void restore(TileEntity tile, NBTTagCompound tag) throws Exception {
        if (!tag.getString("Class").equals(VisualAdapters.typeName(tile)) || !tag.hasKey("Sync", 10)) return;
        Class<?> syncTypeClass = Class.forName(SYNC_TYPE);
        Object syncEnum = syncTypeClass.getField("SYNC").get(null);
        Reflect.call(tile, "readData", new Class<?>[] {NBTTagCompound.class, syncTypeClass},
            tag.getCompoundTag("Sync").copy(), syncEnum);
    }
}
