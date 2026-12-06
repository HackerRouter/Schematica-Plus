package cofh.thermaldynamics.block;

import cofh.core.block.TileCoFHBase;
import cofh.core.network.ITilePacketHandler;
import cofh.core.network.PacketCoFHBase;

import net.minecraft.nbt.NBTTagCompound;

public class TileTDBase extends TileCoFHBase implements ITilePacketHandler {
    public String[] neighborTypes = {"NONE", "NONE", "NONE", "NONE", "NONE", "NONE"};
    public short[] attachmentIds = new short[6];
    public int facadeMask;
    public boolean recalcCalled;

    public void recalcFacadeMask() {
        recalcCalled = true;
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        for (int i = 0; i < 6; i++) {
            if (attachmentIds[i] != 0) {
                NBTTagCompound entry = new NBTTagCompound();
                entry.setShort("id", attachmentIds[i]);
                tag.setTag("attachment" + i, entry);
            }
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        for (int i = 0; i < 6; i++) {
            attachmentIds[i] = tag.hasKey("attachment" + i, 10) ? tag.getCompoundTag("attachment" + i).getShort("id") : 0;
        }
    }

    @Override public void handleTilePacket(PacketCoFHBase payload, boolean isServer) {}
}
