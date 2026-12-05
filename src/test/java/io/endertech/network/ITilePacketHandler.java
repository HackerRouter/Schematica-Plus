package io.endertech.network;

public interface ITilePacketHandler {
    void handleTilePacket(PacketETBase packet, boolean isServer);
}
