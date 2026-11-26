package advsolar.common.tiles;

public class TileEntityMolecularTransformer extends TileEntityBase {
    private short facing = 2;
    private boolean isActive;
    private boolean prevActiveState;

    public void setTestState(short facing, boolean active) {
        this.facing = facing;
        this.isActive = active;
    }

    @Override public short getFacing() { return facing; }

    public boolean isActive() { return isActive; }

    public boolean getPrevActiveState() { return prevActiveState; }
}
