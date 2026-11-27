package com.github.lunatrius.schematica.compat;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import com.github.lunatrius.schematica.api.ISchematicVisualAdapter;

final class SecretRoomsVisualAdapter implements ISchematicVisualAdapter {
    private static final String TILE_CAMO = "com.github.abrarsyed.secretroomsmod.blocks.TileEntityCamo";

    @Override public String id() { return "secretrooms:camo"; }

    @Override public String protocol() { return VisualAdapters.environmentProtocol(); }

    @Override public boolean supports(TileEntity tile) {
        return Reflect.is(tile, TILE_CAMO);
    }

    @Override public boolean replacesDescriptionPacket(TileEntity tile) { return true; }

    @Override public NBTTagCompound capture(TileEntity tile) {
        NBTTagCompound nbt = new NBTTagCompound();
        tile.writeToNBT(nbt);
        nbt.removeTag("x");
        nbt.removeTag("y");
        nbt.removeTag("z");
        nbt.removeTag("id");
        if (nbt.hasNoTags()) return null;
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("Class", VisualAdapters.typeName(tile));
        tag.setTag("Camo", nbt);
        return tag;
    }

    @Override public void restore(TileEntity tile, NBTTagCompound tag) {
        if (!tag.getString("Class").equals(VisualAdapters.typeName(tile)) || !tag.hasKey("Camo", 10)) return;
        NBTTagCompound camo = (NBTTagCompound) tag.getCompoundTag("Camo").copy();
        camo.setInteger("x", tile.xCoord);
        camo.setInteger("y", tile.yCoord);
        camo.setInteger("z", tile.zCoord);
        tile.readFromNBT(camo);
    }
}
