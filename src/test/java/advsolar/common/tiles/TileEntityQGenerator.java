package advsolar.common.tiles;

public class TileEntityQGenerator extends TileEntityBase {
    private short facing = 3;
    public boolean active;

    public void setTestFacing(short facing) { this.facing = facing; }

    @Override public short getFacing() { return facing; }

    @Override public boolean getActive() { return active; }
}
