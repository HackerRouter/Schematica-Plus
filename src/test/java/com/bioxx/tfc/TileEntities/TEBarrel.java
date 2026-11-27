package com.bioxx.tfc.TileEntities;

import net.minecraft.nbt.NBTTagCompound;

public class TEBarrel extends NetworkTileEntity {
    public int barrelType;

    @Override
    public void createInitNBT(NBTTagCompound nbt) {
        nbt.setInteger("barrelType", barrelType);
    }

    @Override
    public void handleInitPacket(NBTTagCompound nbt) {
        barrelType = nbt.getInteger("barrelType");
    }
}
