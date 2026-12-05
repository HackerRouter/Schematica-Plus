package io.endertech.tile;

import io.endertech.network.ITilePacketHandler;
import io.endertech.network.PacketETBase;
import io.endertech.network.PacketTile;
import net.minecraft.tileentity.TileEntity;

public class TileET extends TileEntity implements ITilePacketHandler {
    public int syncedValue;

    public PacketETBase getPacket() {
        PacketTile packet = new PacketTile();
        packet.addInt(xCoord);
        packet.addInt(yCoord);
        packet.addInt(zCoord);
        packet.addInt(syncedValue);
        return packet;
    }

    @Override
    public void handleTilePacket(PacketETBase packet, boolean isServer) {
        syncedValue = packet.getInt();
    }
}
