package advsolar.common.tiles;

import net.minecraft.tileentity.TileEntity;

public class TileEntityBase extends TileEntity {
    public boolean active;
    public short facing = 5;
    public boolean prevActive;
    public short prevFacing;

    public boolean getActive() { return active; }

    public short getFacing() { return facing; }
}
