package sonar.core.common.tileentity;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import sonar.core.helpers.NBTHelper;
import sonar.core.network.utils.ISyncTile;

public class TileEntitySonar extends TileEntity implements ISyncTile {
    public int channel;

    @Override
    public void writeData(NBTTagCompound nbt, NBTHelper.SyncType type) {
        if (type == NBTHelper.SyncType.SYNC) {
            nbt.setInteger("channel", channel);
        }
    }

    @Override
    public void readData(NBTTagCompound nbt, NBTHelper.SyncType type) {
        if (type == NBTHelper.SyncType.SYNC) {
            channel = nbt.getInteger("channel");
        }
    }
}
