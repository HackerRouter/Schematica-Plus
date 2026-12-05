package sonar.core.network.utils;

import net.minecraft.nbt.NBTTagCompound;
import sonar.core.helpers.NBTHelper;

public interface ISyncTile {
    void readData(NBTTagCompound nbt, NBTHelper.SyncType type);
    void writeData(NBTTagCompound nbt, NBTHelper.SyncType type);
}
