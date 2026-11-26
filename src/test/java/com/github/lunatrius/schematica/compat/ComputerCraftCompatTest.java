package com.github.lunatrius.schematica.compat;

import org.junit.Test;

import dan200.computercraft.shared.computer.blocks.TileComputerBase;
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
}
