package com.github.lunatrius.schematica.compat;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import com.github.lunatrius.schematica.world.schematic.BlockMetaTransform;
import org.junit.Test;
import powercrystals.minefactoryreloaded.block.BlockRedNetLogic;
import powercrystals.minefactoryreloaded.block.transport.BlockConveyor;
import powercrystals.minefactoryreloaded.tile.base.TileEntityFactory;
import powercrystals.minefactoryreloaded.tile.rednet.TileEntityRedNetCable;
import powercrystals.minefactoryreloaded.tile.rednet.TileEntityRedNetEnergy;
import powercrystals.minefactoryreloaded.tile.rednet.TileEntityRedNetLogic;
import powercrystals.minefactoryreloaded.tile.transport.TileEntityPlasticPipe;

import static org.junit.Assert.*;

public class MFRCompatTest {
    @Test public void rotatesAndMirrorsFactoryFacing() {
        TileFacingAdapter adapter = new TileFacingAdapter();
        TileEntityFactory factory = new TileEntityFactory();
        assertTrue(adapter.supports(factory));

        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("rotation", 2);
        adapter.transformNBT(factory, tag, 'Y');
        assertEquals(5, tag.getInteger("rotation"));

        adapter.transformNBT(factory, tag, 'x');
        assertEquals(4, tag.getInteger("rotation"));
    }

    @Test public void rotatesAndMirrorsRedNetCableEnergyAndPlasticPipeSides() {
        TileFacingAdapter adapter = new TileFacingAdapter();
        TileEntityRedNetEnergy energy = new TileEntityRedNetEnergy();
        assertTrue(adapter.supports(energy));

        NBTTagCompound tag = new NBTTagCompound();
        tag.setIntArray("sideSubnets", new int[] {0, 1, 2, 3, 4, 5});
        tag.setByteArray("cableMode", new byte[] {10, 11, 12, 13, 14, 15, 99});
        tag.setByteArray("SideMode", new byte[] {20, 21, 22, 23, 24, 25, 77});
        adapter.transformNBT(energy, tag, 'Y');
        assertArrayEquals(new int[] {0, 1, 4, 5, 3, 2}, tag.getIntArray("sideSubnets"));
        assertArrayEquals(new byte[] {10, 11, 14, 15, 13, 12, 99}, tag.getByteArray("cableMode"));
        assertArrayEquals(new byte[] {20, 21, 24, 25, 23, 22, 77}, tag.getByteArray("SideMode"));

        TileEntityRedNetCable cable = new TileEntityRedNetCable();
        assertTrue(adapter.supports(cable));

        TileEntityPlasticPipe pipe = new TileEntityPlasticPipe();
        assertTrue(adapter.supports(pipe));
        NBTTagCompound pipeTag = new NBTTagCompound();
        pipeTag.setByteArray("SideMode", new byte[] {0, 1, 2, 3, 4, 5, 42});
        adapter.transformNBT(pipe, pipeTag, 'z');
        assertArrayEquals(new byte[] {0, 1, 3, 2, 4, 5, 42}, pipeTag.getByteArray("SideMode"));
    }

    @Test public void rotatesAndMirrorsRedNetLogicCircuitBuffers() {
        TileFacingAdapter adapter = new TileFacingAdapter();
        TileEntityRedNetLogic prc = new TileEntityRedNetLogic();
        assertTrue(adapter.supports(prc));

        NBTTagCompound inSide = new NBTTagCompound();
        inSide.setInteger("buffer", 2);
        inSide.setInteger("pin", 3);
        NBTTagCompound inConst = new NBTTagCompound();
        inConst.setInteger("buffer", 12);
        inConst.setInteger("pin", 1);
        NBTTagList inputs = new NBTTagList();
        inputs.appendTag(inSide);
        inputs.appendTag(inConst);

        NBTTagCompound outSide = new NBTTagCompound();
        outSide.setInteger("buffer", 8);
        outSide.setInteger("pin", 4);
        NBTTagCompound outVar = new NBTTagCompound();
        outVar.setInteger("buffer", 13);
        outVar.setInteger("pin", 2);
        NBTTagList outputs = new NBTTagList();
        outputs.appendTag(outSide);
        outputs.appendTag(outVar);

        NBTTagCompound circuit = new NBTTagCompound();
        circuit.setTag("inputPins", inputs);
        circuit.setTag("outputPins", outputs);
        NBTTagList circuits = new NBTTagList();
        circuits.appendTag(circuit);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("circuits", circuits);

        adapter.transformNBT(prc, tag, 'Y');
        NBTTagCompound turned = tag.getTagList("circuits", 10).getCompoundTagAt(0);
        assertEquals(5, turned.getTagList("inputPins", 10).getCompoundTagAt(0).getInteger("buffer"));
        assertEquals(12, turned.getTagList("inputPins", 10).getCompoundTagAt(1).getInteger("buffer"));
        assertEquals(11, turned.getTagList("outputPins", 10).getCompoundTagAt(0).getInteger("buffer"));
        assertEquals(13, turned.getTagList("outputPins", 10).getCompoundTagAt(1).getInteger("buffer"));
    }

    @Test public void rotatesAndMirrorsConveyorAndRedNetLogicMeta() {
        BlockConveyor conveyor = new BlockConveyor();
        assertEquals(1, BlockMetaTransform.transform(conveyor, 0, 'Y'));
        assertEquals(5, BlockMetaTransform.transform(conveyor, 4, 'Y'));
        assertEquals(9, BlockMetaTransform.transform(conveyor, 8, 'Y'));
        assertEquals(2, BlockMetaTransform.transform(conveyor, 0, 'x'));
        assertEquals(3, BlockMetaTransform.transform(conveyor, 1, 'z'));

        BlockRedNetLogic logic = new BlockRedNetLogic();
        assertEquals(1, BlockMetaTransform.transform(logic, 0, 'Y'));
        assertEquals(2, BlockMetaTransform.transform(logic, 0, 'x'));
        assertEquals(3, BlockMetaTransform.transform(logic, 1, 'z'));
    }
}
