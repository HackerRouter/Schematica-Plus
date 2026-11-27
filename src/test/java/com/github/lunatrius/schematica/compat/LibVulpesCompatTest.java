package com.github.lunatrius.schematica.compat;

import com.github.lunatrius.schematica.world.schematic.BlockMetaTransform;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;
import org.junit.Test;
import zmaster587.libVulpes.block.BlockFullyRotatable;
import zmaster587.libVulpes.block.RotatableBlock;
import zmaster587.libVulpes.tile.TilePointer;

import static org.junit.Assert.assertEquals;

public class LibVulpesCompatTest {
    @Test
    public void rotatableAndFullyRotatableMetadataTransforms() {
        RotatableBlock horizontal = new RotatableBlock();
        assertEquals(ForgeDirection.EAST.ordinal() | 8, BlockMetaTransform.transform(horizontal, ForgeDirection.NORTH.ordinal() | 8, 'Y'));
        assertEquals(ForgeDirection.SOUTH.ordinal(), BlockMetaTransform.transform(horizontal, ForgeDirection.NORTH.ordinal(), 'z'));

        BlockFullyRotatable full = new BlockFullyRotatable();
        assertEquals(ForgeDirection.DOWN.ordinal() | 8, BlockMetaTransform.transform(full, ForgeDirection.UP.ordinal() | 8, 'y'));
        assertEquals(ForgeDirection.EAST.ordinal(), BlockMetaTransform.transform(full, ForgeDirection.NORTH.ordinal(), 'Y'));
    }

    @Test
    public void tilePointerMasterCoordinatesTransform() {
        TilePointer pointer = new TilePointer();
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("x", 10);
        tag.setInteger("y", 64);
        tag.setInteger("z", 20);
        tag.setInteger("masterX", 12);
        tag.setInteger("masterY", 65);
        tag.setInteger("masterZ", 20);

        CoordinateLinks.capture(pointer, tag, 10, 64, 20);
        assertEquals(2, tag.getInteger("masterX"));
        assertEquals(1, tag.getInteger("masterY"));
        assertEquals(0, tag.getInteger("masterZ"));

        CoordinateLinks.transform(pointer, tag, 'Y', 5, 5, 5);
        assertEquals(4, tag.getInteger("masterX"));
        assertEquals(1, tag.getInteger("masterY"));
        assertEquals(2, tag.getInteger("masterZ"));

        tag.setInteger("x", 0);
        tag.setInteger("y", 0);
        tag.setInteger("z", 0);
        CoordinateLinks.paste(CoordinateLinks.specs(TilePointer.class), tag, 50, 70, 80, 0);
        assertEquals(54, tag.getInteger("masterX"));
        assertEquals(71, tag.getInteger("masterY"));
        assertEquals(82, tag.getInteger("masterZ"));
    }
}
