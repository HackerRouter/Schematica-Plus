package gregapi.cover;

import net.minecraft.nbt.NBTTagCompound;

public class CoverData {
    public short[] mIDs = new short[6];
    public short[] mMetas = new short[6];
    public short[] mValues = new short[6];
    public short[] mVisuals = new short[6];
    public NBTTagCompound[] mNBTs = new NBTTagCompound[6];
    public Object[] mBehaviours = new Object[6];
}
