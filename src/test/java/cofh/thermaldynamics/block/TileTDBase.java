package cofh.thermaldynamics.block;

import cofh.core.block.TileCoFHBase;
import cofh.core.network.ITilePacketHandler;
import cofh.core.network.PacketCoFHBase;

public class TileTDBase extends TileCoFHBase implements ITilePacketHandler {
    public static final class DummySideItem {
        public byte side;

        public DummySideItem(byte side) {
            this.side = side;
        }
    }

    public String[] neighborTypes = {"NONE", "NONE", "NONE", "NONE", "NONE", "NONE"};
    public Object[] attachments = new Object[6];
    public Object[] covers = new Object[6];
    public int facadeMask;
    public boolean recalcCalled;

    public void recalcFacadeMask() {
        recalcCalled = true;
    }

    @Override public void handleTilePacket(PacketCoFHBase payload, boolean isServer) {}
}
