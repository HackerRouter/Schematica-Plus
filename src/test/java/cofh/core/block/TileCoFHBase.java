package cofh.core.block;

import net.minecraft.tileentity.TileEntity;

import cofh.core.network.PacketCoFHBase;
import cofh.core.network.PacketTile;

public abstract class TileCoFHBase extends TileEntity {
    public PacketCoFHBase getPacket() {
        return new PacketTile(this);
    }
}
