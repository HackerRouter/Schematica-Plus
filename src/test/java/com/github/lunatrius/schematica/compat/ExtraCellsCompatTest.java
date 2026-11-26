package com.github.lunatrius.schematica.compat;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.Fluid;

import com.github.lunatrius.schematica.world.schematic.BlockMetaTransform;

import extracells.block.BlockHardMEDrive;
import extracells.block.BlockVibrationChamberFluid;
import extracells.block.BlockWalrus;
import extracells.item.ItemPartECBase;
import extracells.part.PartDrive;
import extracells.part.PartFluidInterface;
import extracells.part.PartFluidLevelEmitter;
import extracells.part.PartFluidStorageMonitor;
import extracells.tileentity.TileEntityFluidInterface;
import org.junit.Test;

import static org.junit.Assert.*;

public class ExtraCellsCompatTest {
    @Test public void capturesAndRestoresExtraCellsPartsState() throws Exception {
        PartFluidLevelEmitter emitterSrc = new PartFluidLevelEmitter();
        emitterSrc.setActive(true);
        emitterSrc.setPowerd(true);
        emitterSrc.setClientRedstoneOutput(true);
        NBTTagCompound emitterTag = AE2VisualAdapter.captureObject(emitterSrc);
        PartFluidLevelEmitter emitterDst = new PartFluidLevelEmitter();
        AE2VisualAdapter.restoreObject(emitterDst, emitterTag);
        assertTrue(emitterDst.isActive());
        assertTrue(emitterDst.isPowerd());
        assertTrue(emitterDst.isClientRedstoneOutput());

        PartFluidStorageMonitor monitorSrc = new PartFluidStorageMonitor();
        monitorSrc.setActive(true);
        monitorSrc.setPowerd(true);
        monitorSrc.fluid = new Fluid("ec_test_water");
        monitorSrc.amount = 123456L;
        monitorSrc.locked = true;
        NBTTagCompound monitorTag = AE2VisualAdapter.captureObject(monitorSrc);
        String fluidKey = "extracells.part.PartFluidStorageMonitor#fluid";
        assertTrue(monitorTag.hasKey(fluidKey, 10));
        assertEquals("net.minecraftforge.fluids.Fluid", monitorTag.getCompoundTag(fluidKey).getString("Type"));
        assertEquals("ec_test_water", monitorTag.getCompoundTag(fluidKey).getString("Value"));
        monitorTag.removeTag(fluidKey);
        PartFluidStorageMonitor monitorDst = new PartFluidStorageMonitor();
        AE2VisualAdapter.restoreObject(monitorDst, monitorTag);
        assertTrue(monitorDst.isActive());
        assertTrue(monitorDst.isPowerd());
        assertEquals(123456L, monitorDst.amount);
        assertTrue(monitorDst.locked);

        PartDrive driveSrc = new PartDrive();
        driveSrc.setActive(true);
        driveSrc.setCellStatuses(new byte[] {1, 2, 3, 0, 1, 2});
        NBTTagCompound driveTag = AE2VisualAdapter.captureObject(driveSrc);
        PartDrive driveDst = new PartDrive();
        AE2VisualAdapter.restoreObject(driveDst, driveTag);
        assertTrue(driveDst.isActive());
        assertArrayEquals(new byte[] {1, 2, 3, 0, 1, 2}, driveDst.getCellStatuses());

        PartFluidInterface ifaceSrc = new PartFluidInterface();
        ifaceSrc.setActive(true);
        ifaceSrc.getTank().setCapacity(16000);
        ifaceSrc.setFluidFilter(42);
        NBTTagCompound ifaceTag = AE2VisualAdapter.captureObject(ifaceSrc);
        PartFluidInterface ifaceDst = new PartFluidInterface();
        AE2VisualAdapter.restoreObject(ifaceDst, ifaceTag);
        assertTrue(ifaceDst.isActive());
        assertEquals(16000, ifaceDst.getTank().getCapacity());
        assertEquals(42, ifaceDst.getFluidFilter());
    }

    @Test public void stripsNbtFromExtraCellsPartMaterialTag() {
        ItemStack stack = new ItemStack(new ItemPartECBase(), 1, 3);
        NBTTagCompound nbt = new NBTTagCompound();
        nbt.setString("custom", "config");
        stack.setTagCompound(nbt);
        assertNull(AE2Items.materialTag(stack));
    }

    @Test public void rotatesAndMirrorsFluidInterfaceSideKeys() {
        TileEntityFluidInterface tile = new TileEntityFluidInterface();
        TileFacingAdapter adapter = new TileFacingAdapter();
        assertTrue(adapter.supports(tile));
        NBTTagCompound tag = new NBTTagCompound();
        NBTTagCompound northTank = new NBTTagCompound();
        northTank.setInteger("Amount", 2500);
        tag.setTag("tank#2", northTank);
        tag.setInteger("filter#2", 7);
        adapter.transformNBT(tile, tag, 'Y');
        assertFalse(tag.hasKey("tank#2"));
        assertEquals(2500, tag.getCompoundTag("tank#5").getInteger("Amount"));
        assertFalse(tag.hasKey("filter#2"));
        assertEquals(7, tag.getInteger("filter#5"));
        adapter.transformNBT(tile, tag, 'x');
        assertEquals(2500, tag.getCompoundTag("tank#4").getInteger("Amount"));
        assertEquals(7, tag.getInteger("filter#4"));
    }

    @Test public void rotatesAndMirrorsExtraCellsWallFacingBlocks() {
        BlockWalrus walrus = new BlockWalrus();
        BlockHardMEDrive drive = new BlockHardMEDrive();
        BlockVibrationChamberFluid chamber = new BlockVibrationChamberFluid();
        assertEquals(5, BlockMetaTransform.transform(walrus, 2, 'Y'));
        assertEquals(3, BlockMetaTransform.transform(walrus, 2, 'z'));
        assertEquals(5, BlockMetaTransform.transform(drive, 2, 'Y'));
        assertEquals(4, BlockMetaTransform.transform(drive, 5, 'x'));
        assertEquals(5, BlockMetaTransform.transform(chamber, 2, 'Y'));
        assertEquals(2, BlockMetaTransform.transform(chamber, 3, 'z'));
    }
}
