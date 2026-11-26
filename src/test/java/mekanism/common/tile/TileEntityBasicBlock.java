package mekanism.common.tile;

import java.util.ArrayList;
import io.netty.buffer.ByteBuf;
import mekanism.common.base.ITileNetwork;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

public class TileEntityBasicBlock extends TileEntity implements ITileNetwork {
    public int facing = 2;
    public boolean active;

    @Override public void handlePacketData(ByteBuf dataStream) {
        facing = dataStream.readInt();
        active = dataStream.readBoolean();
    }

    @Override public ArrayList<Object> getNetworkedData(ArrayList<Object> data) {
        data.add(facing);
        data.add(active);
        return data;
    }

    @Override public void writeToNBT(NBTTagCompound nbt) {
        super.writeToNBT(nbt);
        nbt.setInteger("facing", facing);
    }

    @Override public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        facing = nbt.getInteger("facing");
    }
}
