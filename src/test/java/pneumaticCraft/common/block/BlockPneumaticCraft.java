package pneumaticCraft.common.block;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;

public class BlockPneumaticCraft extends Block {
    private final boolean rotatable;
    private final boolean vertical;

    public BlockPneumaticCraft(boolean rotatable, boolean vertical) {
        super(Material.iron);
        this.rotatable = rotatable;
        this.vertical = vertical;
    }

    public boolean isRotatable() {
        return rotatable;
    }

    public boolean canRotateToTopOrBottom() {
        return vertical;
    }
}
