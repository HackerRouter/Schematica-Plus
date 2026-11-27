package gregapi.tileentity.base;

import gregapi.network.IPacket;
import gregapi.network.packets.data.PacketSyncDataByte;
import net.minecraft.tileentity.TileEntity;

public class TileEntityBase03TicksAndSync extends TileEntity {
    public byte syncPayload;

    public IPacket getClientDataPacket(boolean sendAll) {
        return new PacketSyncDataByte(xCoord, yCoord, zCoord, syncPayload);
    }
}
