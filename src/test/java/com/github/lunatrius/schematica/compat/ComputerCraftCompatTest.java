package com.github.lunatrius.schematica.compat;

import org.junit.Test;

import com.github.lunatrius.schematica.world.schematic.BlockMetaTransform;
import dan200.computercraft.shared.computer.blocks.BlockCommandComputer;
import dan200.computercraft.shared.computer.blocks.BlockComputer;
import dan200.computercraft.shared.computer.blocks.TileComputerBase;
import dan200.computercraft.shared.peripheral.common.BlockCable;
import dan200.computercraft.shared.peripheral.common.BlockPeripheral;
import dan200.computercraft.shared.peripheral.diskdrive.TileDiskDrive;
import dan200.computercraft.shared.peripheral.modem.TileCable;
import dan200.computercraft.shared.peripheral.monitor.TileMonitor;
import dan200.computercraft.shared.turtle.blocks.TileTurtle;
import net.minecraft.nbt.NBTTagCompound;
import openperipheral.addons.glasses.TileEntityGlassesBridge;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ComputerCraftCompatTest {
    @Test public void monitorRotatesDirectionAndMirrorsGridIndices() {
        TileFacingAdapter adapter = new TileFacingAdapter();
        TileMonitor monitor = new TileMonitor();
        assertTrue(adapter.supports(monitor));

        NBTTagCompound rotated = new NBTTagCompound();
        rotated.setInteger("dir", 2);
        rotated.setInteger("width", 3);
        rotated.setInteger("height", 2);
        rotated.setInteger("xIndex", 0);
        rotated.setInteger("yIndex", 0);
        adapter.transformNBT(monitor, rotated, 'Y');
        assertEquals(5, rotated.getInteger("dir"));
        assertEquals(0, rotated.getInteger("xIndex"));
        assertEquals(0, rotated.getInteger("yIndex"));

        NBTTagCompound mirroredX = new NBTTagCompound();
        mirroredX.setInteger("dir", 2);
        mirroredX.setInteger("width", 3);
        mirroredX.setInteger("height", 2);
        mirroredX.setInteger("xIndex", 0);
        mirroredX.setInteger("yIndex", 1);
        adapter.transformNBT(monitor, mirroredX, 'x');
        assertEquals(2, mirroredX.getInteger("dir"));
        assertEquals(2, mirroredX.getInteger("xIndex"));
        assertEquals(1, mirroredX.getInteger("yIndex"));

        NBTTagCompound mirroredY = new NBTTagCompound();
        mirroredY.setInteger("dir", 2);
        mirroredY.setInteger("width", 3);
        mirroredY.setInteger("height", 2);
        mirroredY.setInteger("xIndex", 0);
        mirroredY.setInteger("yIndex", 0);
        adapter.transformNBT(monitor, mirroredY, 'y');
        assertEquals(1, mirroredY.getInteger("yIndex"));

        NBTTagCompound floor = new NBTTagCompound();
        floor.setInteger("dir", 14);
        floor.setInteger("width", 3);
        floor.setInteger("height", 2);
        floor.setInteger("xIndex", 0);
        floor.setInteger("yIndex", 0);
        adapter.transformNBT(monitor, floor, 'Y');
        assertEquals(17, floor.getInteger("dir"));
        assertEquals(0, floor.getInteger("xIndex"));
        assertEquals(0, floor.getInteger("yIndex"));
        adapter.transformNBT(monitor, floor, 'x');
        assertEquals(16, floor.getInteger("dir"));
        assertEquals(2, floor.getInteger("xIndex"));
        adapter.transformNBT(monitor, floor, 'y');
        assertEquals(10, floor.getInteger("dir"));
        assertEquals(1, floor.getInteger("yIndex"));
        adapter.transformNBT(monitor, floor, 'y');
        assertEquals(16, floor.getInteger("dir"));
        assertEquals(0, floor.getInteger("yIndex"));
    }

    @Test public void turtleAndDiskDriveRotateDirection() {
        TileFacingAdapter adapter = new TileFacingAdapter();
        TileTurtle turtle = new TileTurtle();
        NBTTagCompound turtleTag = new NBTTagCompound();
        turtleTag.setInteger("dir", 3);
        adapter.transformNBT(turtle, turtleTag, 'Y');
        assertEquals(4, turtleTag.getInteger("dir"));

        TileDiskDrive drive = new TileDiskDrive();
        NBTTagCompound driveTag = new NBTTagCompound();
        driveTag.setInteger("dir", 4);
        adapter.transformNBT(drive, driveTag, 'Y');
        assertEquals(2, driveTag.getInteger("dir"));
    }

    @Test public void copySanitizesComputerDiskCableAndGlassesBridgeIds() {
        NBTTagCompound computerTag = new NBTTagCompound();
        computerTag.setInteger("computerID", 7);
        computerTag.setInteger("instanceID", 11);
        computerTag.setString("label", "Reactor");
        TileNBTCompat.sanitizeModCopy(TileComputerBase.class, computerTag);
        assertFalse(computerTag.hasKey("computerID"));
        assertFalse(computerTag.hasKey("instanceID"));
        assertEquals("Reactor", computerTag.getString("label"));

        NBTTagCompound driveTag = new NBTTagCompound();
        NBTTagCompound item = new NBTTagCompound();
        NBTTagCompound itemTag = new NBTTagCompound();
        itemTag.setInteger("diskID", 42);
        itemTag.setInteger("color", 0xFFFFFF);
        item.setTag("tag", itemTag);
        driveTag.setTag("item", item);
        TileNBTCompat.sanitizeModCopy(TileDiskDrive.class, driveTag);
        assertFalse(driveTag.getCompoundTag("item").getCompoundTag("tag").hasKey("diskID"));
        assertEquals(0xFFFFFF, driveTag.getCompoundTag("item").getCompoundTag("tag").getInteger("color"));

        NBTTagCompound cableTag = new NBTTagCompound();
        cableTag.setInteger("peripheralID", 3);
        TileNBTCompat.sanitizeModCopy(TileCable.class, cableTag);
        assertFalse(cableTag.hasKey("peripheralID"));

        NBTTagCompound bridgeTag = new NBTTagCompound();
        bridgeTag.setLong("guid", 123456789L);
        TileNBTCompat.sanitizeModCopy(TileEntityGlassesBridge.class, bridgeTag);
        assertFalse(bridgeTag.hasKey("guid"));
    }

    @Test public void blockMetadataTransformsComputersCablesAndPeripherals() {
        BlockComputer computer = new BlockComputer();
        assertEquals(5, BlockMetaTransform.transform(computer, 2, 'Y'));
        assertEquals(13, BlockMetaTransform.transform(computer, 10, 'Y'));
        assertEquals(11, BlockMetaTransform.transform(computer, 10, 'z'));

        BlockCommandComputer command = new BlockCommandComputer();
        assertEquals(4, BlockMetaTransform.transform(command, 3, 'Y'));

        BlockCable cable = new BlockCable();
        assertEquals(5, BlockMetaTransform.transform(cable, 2, 'Y'));
        assertEquals(11, BlockMetaTransform.transform(cable, 8, 'Y'));
        assertEquals(1, BlockMetaTransform.transform(cable, 0, 'y'));
        assertEquals(13, BlockMetaTransform.transform(cable, 13, 'Y'));

        BlockPeripheral peripheral = new BlockPeripheral();
        assertEquals(5, BlockMetaTransform.transform(peripheral, 2, 'Y'));
        assertEquals(9, BlockMetaTransform.transform(peripheral, 6, 'Y'));
        assertEquals(1, BlockMetaTransform.transform(peripheral, 0, 'y'));
        assertEquals(6, BlockMetaTransform.transform(peripheral, 1, 'X'));
        assertEquals(0, BlockMetaTransform.transform(peripheral, 6, 'X'));
        assertEquals(10, BlockMetaTransform.transform(peripheral, 10, 'Y'));
        assertEquals(11, BlockMetaTransform.transform(peripheral, 11, 'Y'));
        assertEquals(12, BlockMetaTransform.transform(peripheral, 12, 'Y'));
    }
}
