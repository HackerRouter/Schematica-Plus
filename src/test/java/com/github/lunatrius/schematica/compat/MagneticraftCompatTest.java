package com.github.lunatrius.schematica.compat;

import com.cout970.magneticraft.block.BlockConveyorLow;
import com.cout970.magneticraft.block.BlockInserter;
import com.cout970.magneticraft.block.multiblock.controllers.BlockCrusher;
import com.cout970.magneticraft.tileentity.multiblock.TileMB_Base;
import com.cout970.magneticraft.tileentity.pole.TileElectricPoleTier1;
import com.cout970.magneticraft.tileentity.shelf.TileShelfFiller;
import com.github.lunatrius.schematica.world.schematic.BlockMetaTransform;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.ForgeDirection;
import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

public class MagneticraftCompatTest {
    @Test
    public void conveyorInserterAndMultiblockControllerMetaTransforms() {
        BlockConveyorLow conveyor = new BlockConveyorLow();
        assertEquals(1, BlockMetaTransform.transform(conveyor, 0, 'Y'));
        assertEquals(8, BlockMetaTransform.transform(conveyor, 0, 'y'));
        assertEquals(5, BlockMetaTransform.transform(conveyor, 4, 'Y'));

        BlockInserter inserter = new BlockInserter();
        assertEquals(ForgeDirection.EAST.ordinal(), BlockMetaTransform.transform(inserter, ForgeDirection.NORTH.ordinal(), 'Y'));

        BlockCrusher crusher = new BlockCrusher();
        assertEquals(7, BlockMetaTransform.transform(crusher, 4, 'Y'));
        assertEquals(5, BlockMetaTransform.transform(crusher, 4, 'z'));
    }

    @Test
    public void multiblockCoreShelfOffsetAndPoleWireLinksTransform() {
        TileMB_Base part = new TileMB_Base();
        NBTTagCompound partTag = new NBTTagCompound();
        partTag.setInteger("x", 10);
        partTag.setInteger("y", 64);
        partTag.setInteger("z", 20);
        partTag.setIntArray("core", new int[] {12, 65, 20});
        partTag.setByte("Dire", (byte) ForgeDirection.NORTH.ordinal());

        CoordinateLinks.capture(part, partTag, 10, 64, 20);
        CoordinateLinks.transform(part, partTag, 'Y', 5, 5, 5);
        assertArrayEquals(new int[] {4, 1, 2}, partTag.getIntArray("core"));

        TileFacingAdapter facing = new TileFacingAdapter();
        facing.transformNBT(part, partTag, 'Y');
        assertEquals((byte) ForgeDirection.EAST.ordinal(), partTag.getByte("Dire"));

        TileShelfFiller filler = new TileShelfFiller();
        NBTTagCompound fillerTag = new NBTTagCompound();
        fillerTag.setInteger("offsetX", 1);
        fillerTag.setInteger("offsetY", 2);
        fillerTag.setInteger("offsetZ", 0);
        CoordinateLinks.capture(filler, fillerTag, 0, 0, 0);
        CoordinateLinks.transform(filler, fillerTag, 'Y', 5, 5, 5);
        assertEquals(0, fillerTag.getInteger("offsetX"));
        assertEquals(2, fillerTag.getInteger("offsetY"));
        assertEquals(1, fillerTag.getInteger("offsetZ"));

        TileElectricPoleTier1 pole = new TileElectricPoleTier1();
        NBTTagCompound poleTag = new NBTTagCompound();
        poleTag.setInteger("x", 10);
        poleTag.setInteger("y", 64);
        poleTag.setInteger("z", 20);
        NBTTagList connect = new NBTTagList();
        NBTTagCompound wire = new NBTTagCompound();
        wire.setInteger("Start_x", 10);
        wire.setInteger("Start_y", 64);
        wire.setInteger("Start_z", 20);
        wire.setInteger("End_x", 12);
        wire.setInteger("End_y", 64);
        wire.setInteger("End_z", 20);
        connect.appendTag(wire);
        poleTag.setTag("connect", connect);

        CoordinateLinks.capture(pole, poleTag, 10, 64, 20);
        CoordinateLinks.transform(pole, poleTag, 'Y', 5, 5, 5);
        NBTTagCompound rotatedWire = poleTag.getTagList("connect", 10).getCompoundTagAt(0);
        assertEquals(4, rotatedWire.getInteger("Start_x"));
        assertEquals(0, rotatedWire.getInteger("Start_z"));
        assertEquals(4, rotatedWire.getInteger("End_x"));
        assertEquals(2, rotatedWire.getInteger("End_z"));
    }
}
