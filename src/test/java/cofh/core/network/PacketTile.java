package cofh.core.network;

import net.minecraft.tileentity.TileEntity;

public class PacketTile extends PacketCoFHBase {
    public PacketTile() {}

    public PacketTile(TileEntity tile) {
        addInt(tile.xCoord);
        addInt(tile.yCoord);
        addInt(tile.zCoord);
    }
}
