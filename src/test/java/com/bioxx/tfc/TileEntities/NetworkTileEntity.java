package com.bioxx.tfc.TileEntities;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

public abstract class NetworkTileEntity extends TileEntity {
    public abstract void createInitNBT(NBTTagCompound nbt);
    public abstract void handleInitPacket(NBTTagCompound nbt);
}
