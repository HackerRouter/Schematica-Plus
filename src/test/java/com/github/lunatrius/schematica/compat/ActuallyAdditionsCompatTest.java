package com.github.lunatrius.schematica.compat;

import com.github.lunatrius.schematica.world.schematic.BlockMetaTransform;
import de.ellpeck.actuallyadditions.mod.blocks.BlockFurnaceDouble;
import de.ellpeck.actuallyadditions.mod.blocks.BlockLaserRelay;
import de.ellpeck.actuallyadditions.mod.tile.TileEntityPhantomface;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class ActuallyAdditionsCompatTest {
    @Test
    public void phantomfaceCoordinatesCaptureRotateAndPaste() {
        TileEntityPhantomface tile = new TileEntityPhantomface();
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("x", 10);
        tag.setInteger("y", 64);
        tag.setInteger("z", 20);
        tag.setInteger("XCoordOfTileStored", 12);
        tag.setInteger("YCoordOfTileStored", 65);
        tag.setInteger("ZCoordOfTileStored", 20);
        tag.setInteger("WorldOfTileStored", 0);

        CoordinateLinks.capture(tile, tag, 10, 64, 20);
        CoordinateLinks.transform(tile, tag, 'Y', 5, 5, 5);
        assertEquals(4, tag.getInteger("XCoordOfTileStored"));
        assertEquals(1, tag.getInteger("YCoordOfTileStored"));
        assertEquals(2, tag.getInteger("ZCoordOfTileStored"));

        tag.setInteger("x", 0);
        tag.setInteger("y", 0);
        tag.setInteger("z", 0);
        CoordinateLinks.paste(CoordinateLinks.specs(TileEntityPhantomface.class), tag, 50, 70, 80, 1);
        assertEquals(54, tag.getInteger("XCoordOfTileStored"));
        assertEquals(71, tag.getInteger("YCoordOfTileStored"));
        assertEquals(82, tag.getInteger("ZCoordOfTileStored"));
        assertEquals(1, tag.getInteger("WorldOfTileStored"));
    }

    @Test
    public void laserRelayAndDoubleFurnaceMetadataTransforms() {
        BlockLaserRelay relay = new BlockLaserRelay();
        assertEquals(ForgeDirection.EAST.ordinal(), BlockMetaTransform.transform(relay, ForgeDirection.NORTH.ordinal(), 'Y'));
        assertEquals(ForgeDirection.DOWN.ordinal(), BlockMetaTransform.transform(relay, ForgeDirection.UP.ordinal(), 'y'));

        BlockFurnaceDouble furnace = new BlockFurnaceDouble();
        assertEquals(3, BlockMetaTransform.transform(furnace, 0, 'Y'));
        assertEquals(1, BlockMetaTransform.transform(furnace, 0, 'z'));
    }
}
