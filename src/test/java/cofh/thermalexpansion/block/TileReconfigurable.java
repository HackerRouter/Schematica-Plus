package cofh.thermalexpansion.block;

import cofh.api.tileentity.ISecurable;
import cofh.core.block.TileCoFHBase;
import cofh.core.network.ITilePacketHandler;
import cofh.core.network.PacketCoFHBase;

public class TileReconfigurable extends TileCoFHBase implements ITilePacketHandler, ISecurable {
    public byte facing = 3;
    public boolean isActive;
    public byte[] sideCache = new byte[6];
    public boolean lastIsServer = true;

    @Override public PacketCoFHBase getPacket() {
        PacketCoFHBase payload = super.getPacket();
        payload.addByte(facing);
        payload.addBool(isActive);
        payload.addByteArray(sideCache);
        return payload;
    }

    @Override public void handleTilePacket(PacketCoFHBase payload, boolean isServer) {
        lastIsServer = isServer;
        facing = payload.getByte();
        isActive = payload.getBool();
        payload.getByteArray(sideCache);
    }
}
