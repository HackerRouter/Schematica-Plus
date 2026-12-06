package com.github.lunatrius.schematica.compat;

import org.junit.Test;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import noppes.npcs.blocks.tiles.TileBarrel;
import noppes.npcs.blocks.tiles.TileBigSign;
import noppes.npcs.blocks.tiles.TileBorder;
import noppes.npcs.blocks.tiles.TileCandle;
import noppes.npcs.blocks.tiles.TileColorable;
import noppes.npcs.blocks.tiles.TileCouchWool;
import noppes.npcs.blocks.tiles.TileLamp;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CustomNPCsCompatTest {
    @Test public void colorableDecorationsRotateAndMirrorFourWay() {
        TileFacingAdapter adapter = new TileFacingAdapter();
        TileColorable chair = new TileColorable();
        assertTrue(adapter.supports(chair));

        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("BannerRotation", 0);
        adapter.transformNBT(chair, tag, 'Y');
        assertEquals(1, tag.getInteger("BannerRotation"));

        NBTTagCompound mirrored = new NBTTagCompound();
        mirrored.setInteger("BannerRotation", 1);
        adapter.transformNBT(chair, mirrored, 'x');
        assertEquals(3, mirrored.getInteger("BannerRotation"));
    }

    @Test public void eightWayDecorationsRotateAndMirrorEightWay() {
        TileFacingAdapter adapter = new TileFacingAdapter();
        TileBarrel barrel = new TileBarrel();
        TileLamp lamp = new TileLamp();

        NBTTagCompound rotated = new NBTTagCompound();
        rotated.setInteger("BannerRotation", 1);
        adapter.transformNBT(barrel, rotated, 'Y');
        assertEquals(3, rotated.getInteger("BannerRotation"));

        NBTTagCompound mirrored = new NBTTagCompound();
        mirrored.setInteger("BannerRotation", 1);
        adapter.transformNBT(lamp, mirrored, 'x');
        assertEquals(7, mirrored.getInteger("BannerRotation"));

        TileCandle candle = new TileCandle();
        NBTTagCompound candleTag = new NBTTagCompound();
        candleTag.setInteger("BannerRotation", 1);
        adapter.transformNBT(candle, candleTag, 'Y');
        assertEquals(3, candleTag.getInteger("BannerRotation"));
    }

    @Test public void couchSignAndBorderTransformCorrectly() {
        TileFacingAdapter adapter = new TileFacingAdapter();
        TileCouchWool couch = new TileCouchWool();
        NBTTagCompound couchTag = new NBTTagCompound();
        couchTag.setInteger("BannerRotation", 0);
        couchTag.setBoolean("CouchLeft", true);
        couchTag.setBoolean("CouchRight", false);
        couchTag.setBoolean("CouchCornerLeft", false);
        couchTag.setBoolean("CouchCornerRight", true);
        adapter.transformNBT(couch, couchTag, 'x');
        assertEquals(0, couchTag.getInteger("BannerRotation"));
        assertFalse(couchTag.getBoolean("CouchLeft"));
        assertTrue(couchTag.getBoolean("CouchRight"));
        assertTrue(couchTag.getBoolean("CouchCornerLeft"));
        assertFalse(couchTag.getBoolean("CouchCornerRight"));

        TileBigSign sign = new TileBigSign();
        NBTTagCompound signTag = new NBTTagCompound();
        signTag.setInteger("SignRotation", 2);
        adapter.transformNBT(sign, signTag, 'Y');
        assertEquals(3, signTag.getInteger("SignRotation"));

        TileBorder border = new TileBorder();
        NBTTagCompound borderTag = new NBTTagCompound();
        borderTag.setInteger("BorderRotation", 3);
        adapter.transformNBT(border, borderTag, 'Y');
        assertEquals(0, borderTag.getInteger("BorderRotation"));
    }

    @Test public void npcEntityPasteResetsStaleWaypointsAndStartPos() {
        NBTTagCompound npcTag = new NBTTagCompound();
        npcTag.setIntArray("StartPosNew", new int[] {100, 64, 200});
        NBTTagList path = new NBTTagList();
        NBTTagCompound point = new NBTTagCompound();
        point.setIntArray("Array", new int[] {105, 64, 205});
        path.appendTag(point);
        npcTag.setTag("MovingPathNew", path);
        npcTag.setInteger("MovingPos", 2);

        TileNBTCompat.prepareEntityCopy(npcTag, -12.3, 70.0, 45.9);
        assertArrayEquals(new int[] {-13, 70, 45}, npcTag.getIntArray("StartPosNew"));
        assertFalse(npcTag.hasKey("MovingPathNew"));
        assertEquals(0, npcTag.getInteger("MovingPos"));
    }
}
