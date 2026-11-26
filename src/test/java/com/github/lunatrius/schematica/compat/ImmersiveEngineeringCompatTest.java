package com.github.lunatrius.schematica.compat;

import net.minecraft.nbt.NBTTagCompound;

import blusunrize.immersiveengineering.common.blocks.TileEntityIEBase;
import blusunrize.immersiveengineering.common.blocks.metal.TileEntityFloodlight;
import blusunrize.immersiveengineering.common.blocks.metal.TileEntityMultiblockPart;
import blusunrize.immersiveengineering.common.blocks.metal.TileEntityTransformer;
import org.junit.Test;

import static org.junit.Assert.*;

public class ImmersiveEngineeringCompatTest {
    @Test public void rotatesAndMirrorsMultiblockFacingOffsetAndMirroredFlag() {
        TileFacingAdapter adapter = new TileFacingAdapter();
        TileEntityMultiblockPart part = new TileEntityMultiblockPart();
        assertTrue(adapter.supports(part));

        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("facing", 2);
        tag.setIntArray("offset", new int[] {1, 2, 3});
        tag.setBoolean("mirrored", false);

        adapter.transformNBT(part, tag, 'Y');
        assertEquals(5, tag.getInteger("facing"));
        assertArrayEquals(new int[] {-3, 2, 1}, tag.getIntArray("offset"));
        assertFalse(tag.getBoolean("mirrored"));

        adapter.transformNBT(part, tag, 'x');
        assertEquals(4, tag.getInteger("facing"));
        assertArrayEquals(new int[] {3, 2, 1}, tag.getIntArray("offset"));
        assertTrue(tag.getBoolean("mirrored"));
    }

    @Test public void rotatesAndMirrorsSideConfigSocketsAndSorterFilters() {
        TileFacingAdapter adapter = new TileFacingAdapter();
        TileEntityIEBase device = new TileEntityIEBase();
        assertTrue(adapter.supports(device));

        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("facing", 3);
        tag.setIntArray("sideConfig", new int[] {-1, 0, 1, -1, 0, 1});
        tag.setIntArray("sockets", new int[] {0, 0, 1, 0, 0, 0});
        tag.setIntArray("sideFilter", new int[] {0, 1, 2, 3, 4, 5});

        adapter.transformNBT(device, tag, 'Y');
        assertEquals(4, tag.getInteger("facing"));
        assertArrayEquals(new int[] {-1, 0, 0, 1, -1, 1}, tag.getIntArray("sideConfig"));
        assertArrayEquals(new int[] {0, 0, 0, 0, 0, 1}, tag.getIntArray("sockets"));
        assertArrayEquals(new int[] {0, 1, 4, 5, 3, 2}, tag.getIntArray("sideFilter"));
    }

    @Test public void rotatesTransformerPostAttachedAndFloodlightSide() {
        TileFacingAdapter adapter = new TileFacingAdapter();
        TileEntityTransformer transformer = new TileEntityTransformer();
        NBTTagCompound tTag = new NBTTagCompound();
        tTag.setInteger("facing", 2);
        tTag.setInteger("postAttached", 4);
        adapter.transformNBT(transformer, tTag, 'Y');
        assertEquals(5, tTag.getInteger("facing"));
        assertEquals(2, tTag.getInteger("postAttached"));

        NBTTagCompound unattached = new NBTTagCompound();
        unattached.setInteger("facing", 2);
        unattached.setInteger("postAttached", 0);
        adapter.transformNBT(transformer, unattached, 'X');
        assertEquals(0, unattached.getInteger("postAttached"));

        TileEntityFloodlight floodlight = new TileEntityFloodlight();
        NBTTagCompound fTag = new NBTTagCompound();
        fTag.setInteger("facing", 2);
        fTag.setInteger("side", 4);
        adapter.transformNBT(floodlight, fTag, 'Y');
        assertEquals(5, fTag.getInteger("facing"));
        assertEquals(2, fTag.getInteger("side"));
    }
}
