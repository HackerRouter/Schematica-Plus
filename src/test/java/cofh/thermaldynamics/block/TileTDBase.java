package cofh.thermaldynamics.block;

import cofh.core.block.TileCoFHBase;
import cofh.core.network.ITilePacketHandler;
import cofh.core.network.PacketCoFHBase;

public class TileTDBase extends TileCoFHBase implements ITilePacketHandler {
    public String[] neighborTypes = {"NONE", "NONE", "NONE", "NONE", "NONE", "NONE"};
    public int facadeMask;
    public boolean recalcCalled;

    public void recalcFacadeMask() {
        recalcCalled = true;
    }

    @Override public void handleTilePacket(PacketCoFHBase payload, boolean isServer) {}
}
