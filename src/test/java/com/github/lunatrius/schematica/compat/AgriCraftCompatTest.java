package com.github.lunatrius.schematica.compat;

import net.minecraft.nbt.NBTTagCompound;

import com.InfinityRaider.AgriCraft.tileentity.TileEntityAgricraft;
import com.InfinityRaider.AgriCraft.tileentity.decoration.TileEntityGrate;
import com.InfinityRaider.AgriCraft.tileentity.irrigation.TileEntityTank;
import org.junit.Test;

import static org.junit.Assert.*;

public class AgriCraftCompatTest {
    @Test public void rotatesAndMirrorsAgricraftBaseDirection() {
        TileFacingAdapter adapter = new TileFacingAdapter();
        TileEntityAgricraft tile = new TileEntityAgricraft();
        assertTrue(adapter.supports(tile));

        NBTTagCompound tag = new NBTTagCompound();
        tag.setByte("direction", (byte) 2);
        adapter.transformNBT(tile, tag, 'Y');
        assertEquals((byte) 5, tag.getByte("direction"));

        adapter.transformNBT(tile, tag, 'x');
        assertEquals((byte) 4, tag.getByte("direction"));

        NBTTagCompound unknown = new NBTTagCompound();
        unknown.setByte("direction", (byte) 6);
        adapter.transformNBT(tile, unknown, 'Y');
        assertEquals((byte) 6, unknown.getByte("direction"));
    }

    @Test public void rotatesAndMirrorsWaterTankMultiBlockData() {
        TileFacingAdapter adapter = new TileFacingAdapter();
        TileEntityTank tank = new TileEntityTank();
        assertTrue(adapter.supports(tank));

        NBTTagCompound mb = new NBTTagCompound();
        mb.setInteger("agricraftX", 0);
        mb.setInteger("agricraftY", 1);
        mb.setInteger("agricraftZ", 2);
        mb.setInteger("agricraftX2", 2);
        mb.setInteger("agricraftY2", 2);
        mb.setInteger("agricraftZ2", 3);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("agricraft_MultiBlock", mb);

        adapter.transformNBT(tank, tag, 'Y');
        NBTTagCompound rotated = tag.getCompoundTag("agricraft_MultiBlock");
        assertEquals(0, rotated.getInteger("agricraftX"));
        assertEquals(1, rotated.getInteger("agricraftY"));
        assertEquals(0, rotated.getInteger("agricraftZ"));
        assertEquals(3, rotated.getInteger("agricraftX2"));
        assertEquals(2, rotated.getInteger("agricraftY2"));
        assertEquals(2, rotated.getInteger("agricraftZ2"));

        adapter.transformNBT(tank, tag, 'x');
        NBTTagCompound mirrored = tag.getCompoundTag("agricraft_MultiBlock");
        assertEquals(2, mirrored.getInteger("agricraftX"));
        assertEquals(1, mirrored.getInteger("agricraftY"));
        assertEquals(0, mirrored.getInteger("agricraftZ"));
    }

    @Test public void rotatesAndMirrorsGratePlaneOffsetAndVines() {
        TileFacingAdapter adapter = new TileFacingAdapter();
        TileEntityGrate grate = new TileEntityGrate();
        assertTrue(adapter.supports(grate));

        NBTTagCompound tag = new NBTTagCompound();
        tag.setShort("ac_Flag", (short) 0);
        tag.setShort("meta", (short) 0);
        tag.setShort("weed", (short) 1);

        adapter.transformNBT(grate, tag, 'Y');
        assertEquals((short) 1, tag.getShort("ac_Flag"));
        assertEquals((short) 2, tag.getShort("meta"));
        assertEquals((short) 2, tag.getShort("weed"));

        adapter.transformNBT(grate, tag, 'x');
        assertEquals((short) 1, tag.getShort("ac_Flag"));
        assertEquals((short) 0, tag.getShort("meta"));
        assertEquals((short) 1, tag.getShort("weed"));
    }
}
