package sonar.core.common.block;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;

public class SonarBlock extends Block {
    public boolean orientation;

    public SonarBlock(boolean orientation) {
        super(Material.iron);
        this.orientation = orientation;
    }
}
