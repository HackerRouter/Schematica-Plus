package erogenousbeef.core.multiblock.rectangular;

import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

public class RectangularMultiblockTileEntityBase extends TileEntity {
    public PartPosition position = PartPosition.Unknown;
    public ForgeDirection outwards = ForgeDirection.UNKNOWN;
}
