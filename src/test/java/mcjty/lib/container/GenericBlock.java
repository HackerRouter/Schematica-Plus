package mcjty.lib.container;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;

public class GenericBlock extends Block {
    private final boolean horizRotation;

    public GenericBlock(boolean horizRotation) {
        super(Material.iron);
        this.horizRotation = horizRotation;
    }

    public boolean isHorizRotation() {
        return horizRotation;
    }
}
