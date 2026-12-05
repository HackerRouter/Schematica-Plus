package mrtjp.core.block;

import codechicken.lib.data.MCDataInput;
import codechicken.lib.data.MCDataOutput;
import net.minecraft.tileentity.TileEntity;

public abstract class InstancedBlockTile extends TileEntity {
    public int syncedState;
    public boolean renderMarked;

    public void writeDesc(MCDataOutput out) {
        out.writeInt(syncedState);
    }

    public void readDesc(MCDataInput in) {
        syncedState = in.readInt();
    }

    public void markRender() {
        renderMarked = true;
    }
}
