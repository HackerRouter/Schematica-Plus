package com.github.abrarsyed.secretroomsmod.blocks;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

public class TileEntityCamo extends TileEntity {
    public String copyBlock = "";
    public boolean[] isCamo = new boolean[6];

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        nbt.setInteger("x", xCoord);
        nbt.setInteger("y", yCoord);
        nbt.setInteger("z", zCoord);
        nbt.setString("copyBlock", copyBlock);
        for (int i = 0; i < 6; i++) {
            nbt.setBoolean("isCamo" + i, isCamo[i]);
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        xCoord = nbt.getInteger("x");
        yCoord = nbt.getInteger("y");
        zCoord = nbt.getInteger("z");
        copyBlock = nbt.getString("copyBlock");
        for (int i = 0; i < 6; i++) {
            isCamo[i] = nbt.getBoolean("isCamo" + i);
        }
    }
}
