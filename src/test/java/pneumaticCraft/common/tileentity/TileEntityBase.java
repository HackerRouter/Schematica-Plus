package pneumaticCraft.common.tileentity;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

public class TileEntityBase extends TileEntity {
    public int packetValue;

    public void writeToPacket(NBTTagCompound tag) {
        tag.setInteger("val", packetValue);
    }

    public void readFromPacket(NBTTagCompound tag) {
        packetValue = tag.getInteger("val");
    }
}
