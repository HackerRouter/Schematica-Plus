package com.bioxx.tfc.TileEntities;

import java.util.BitSet;
import net.minecraft.nbt.NBTTagCompound;

public class TEDetailed extends NetworkTileEntity {
    public BitSet data = new BitSet(512);
    public BitSet quads = new BitSet(8);
    public short typeID;
    public byte metaID;

    @Override
    public void createInitNBT(NBTTagCompound nbt) {
        nbt.setShort("typeID", typeID);
        nbt.setByte("metaID", metaID);
    }

    @Override
    public void handleInitPacket(NBTTagCompound nbt) {
        typeID = nbt.getShort("typeID");
        metaID = nbt.getByte("metaID");
    }
}
