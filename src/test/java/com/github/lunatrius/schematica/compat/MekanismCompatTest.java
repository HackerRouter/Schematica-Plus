package com.github.lunatrius.schematica.compat;

import org.junit.Test;

import defense.common.tile.TileLauncherPrefab;
import mekanism.common.tile.TileEntityBasicBlock;
import mekanism.common.tile.TileEntityBoundingBlock;
import mekanism.common.tile.TileEntityDigitalMiner;
import net.minecraft.nbt.NBTTagCompound;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class MekanismCompatTest {
    @Test public void visualAdapterCapturesAndRestoresNetworkedData() throws Exception {
        MekanismVisualAdapter adapter = new MekanismVisualAdapter();
        TileEntityBasicBlock source = new TileEntityBasicBlock();
        source.facing = 5;
        source.active = true;
        assertTrue(adapter.supports(source));
        assertTrue(adapter.replacesDescriptionPacket(source));

        NBTTagCompound captured = adapter.capture(source);
        assertNotNull(captured);

        TileEntityBasicBlock target = new TileEntityBasicBlock();
        adapter.restore(target, captured);
        assertEquals(5, target.facing);
        assertTrue(target.active);
    }

    @Test public void basicBlockRotatesFacingAndMirrorsRelativeSideConfig() {
        TileFacingAdapter adapter = new TileFacingAdapter();
        TileEntityBasicBlock tile = new TileEntityBasicBlock();
        assertTrue(adapter.supports(tile));

        NBTTagCompound rotated = new NBTTagCompound();
        rotated.setInteger("facing", 3);
        rotated.setBoolean("sideDataStored", true);
        rotated.setByteArray("config0", new byte[] {1, 2, 3, 4, 5, 6});
        adapter.transformNBT(tile, rotated, 'Y');
        assertEquals(4, rotated.getInteger("facing"));
        assertArrayEquals(new byte[] {1, 2, 3, 4, 5, 6}, rotated.getByteArray("config0"));

        NBTTagCompound mirroredX = new NBTTagCompound();
        mirroredX.setInteger("facing", 3);
        mirroredX.setBoolean("sideDataStored", true);
        mirroredX.setByteArray("config0", new byte[] {1, 2, 3, 4, 5, 6});
        adapter.transformNBT(tile, mirroredX, 'x');
        assertEquals(3, mirroredX.getInteger("facing"));
        assertArrayEquals(new byte[] {1, 2, 3, 4, 6, 5}, mirroredX.getByteArray("config0"));

        NBTTagCompound mirroredZ = new NBTTagCompound();
        mirroredZ.setInteger("facing", 3);
        mirroredZ.setBoolean("sideDataStored", true);
        mirroredZ.setByteArray("config0", new byte[] {1, 2, 3, 4, 5, 6});
        adapter.transformNBT(tile, mirroredZ, 'z');
        assertEquals(2, mirroredZ.getInteger("facing"));
        assertArrayEquals(new byte[] {1, 2, 3, 4, 6, 5}, mirroredZ.getByteArray("config0"));
    }

    @Test public void multipartTransformsTransmittersAndGlowPanel() {
        NBTTagCompound pipe = new NBTTagCompound();
        pipe.setInteger("connection2", 1);
        pipe.setInteger("connection4", 2);
        pipe.setIntArray("modes", new int[] {0, 0, 1, 0, 2, 0});
        MultipartTransforms.transformPart("mekanism:diversion_transporter", pipe, 'Y');
        assertEquals(1, pipe.getInteger("connection5"));
        assertEquals(2, pipe.getInteger("connection2"));
        assertArrayEquals(new int[] {0, 0, 2, 0, 0, 1}, pipe.getIntArray("modes"));

        NBTTagCompound glow = new NBTTagCompound();
        glow.setInteger("side", 2);
        MultipartTransforms.transformPart("mekanism:glow_panel", glow, 'Y');
        assertEquals(5, glow.getInteger("side"));
    }

    @Test public void coordinateLinksTrackBoundingBlockMinerAndDefenseLauncher() {
        TileEntityBoundingBlock bounding = new TileEntityBoundingBlock();
        NBTTagCompound boundingTag = new NBTTagCompound();
        boundingTag.setInteger("mainX", 10);
        boundingTag.setInteger("mainY", 65);
        boundingTag.setInteger("mainZ", 20);
        CoordinateLinks.capture(bounding, boundingTag, 10, 64, 20);
        assertEquals(0, boundingTag.getInteger("mainX"));
        assertEquals(1, boundingTag.getInteger("mainY"));
        assertEquals(0, boundingTag.getInteger("mainZ"));

        TileEntityDigitalMiner miner = new TileEntityDigitalMiner();
        NBTTagCompound minerTag = new NBTTagCompound();
        minerTag.setInteger("x", 0);
        minerTag.setInteger("y", 64);
        minerTag.setInteger("z", 0);
        minerTag.setInteger("minY", 10);
        minerTag.setInteger("maxY", 60);
        CoordinateLinks.capture(miner, minerTag, 0, 64, 0);
        assertEquals(-54, minerTag.getInteger("minY"));
        assertEquals(-4, minerTag.getInteger("maxY"));
        CoordinateLinks.transform(miner, minerTag, 'y', 10, 100, 10);
        assertEquals(103, minerTag.getInteger("minY"));
        assertEquals(153, minerTag.getInteger("maxY"));
        CoordinateLinks.paste(CoordinateLinks.rulesFor(TileEntityDigitalMiner.class.getName()), minerTag, 0, 64, 0, 0);
        assertEquals(103, minerTag.getInteger("minY"));
        assertEquals(153, minerTag.getInteger("maxY"));

        TileLauncherPrefab launcher = new TileLauncherPrefab();
        NBTTagCompound launcherTag = new NBTTagCompound();
        NBTTagCompound target = new NBTTagCompound();
        target.setDouble("x", 100.0);
        target.setDouble("y", 70.0);
        target.setDouble("z", 200.0);
        launcherTag.setTag("target", target);
        CoordinateLinks.capture(launcher, launcherTag, 10, 64, 20);
        assertEquals(90.0, launcherTag.getCompoundTag("target").getDouble("x"), 1e-6);
        assertEquals(6.0, launcherTag.getCompoundTag("target").getDouble("y"), 1e-6);
        assertEquals(180.0, launcherTag.getCompoundTag("target").getDouble("z"), 1e-6);
    }
}
