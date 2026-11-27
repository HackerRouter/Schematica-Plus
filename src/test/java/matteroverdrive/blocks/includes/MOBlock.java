package matteroverdrive.blocks.includes;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;

public class MOBlock extends Block {
    private int rotationType;

    public MOBlock(int rotationType) {
        super(Material.iron);
        this.rotationType = rotationType;
    }
}
