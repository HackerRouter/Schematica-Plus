package com.github.lunatrius.schematica.compat;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import com.github.lunatrius.schematica.world.schematic.BlockMetaTransform;
import org.junit.Test;
import unwrittenfun.minecraft.immersiveintegration.blocks.BlockMETransformer;
import unwrittenfun.minecraft.immersiveintegration.blocks.BlockWireConnector;
import unwrittenfun.minecraft.immersiveintegration.tiles.TileIndustrialCokeOven;
import unwrittenfun.minecraft.immersiveintegration.tiles.TileItemRobin;
import unwrittenfun.minecraft.immersiveintegration.tiles.TileWallConnector;

import static org.junit.Assert.*;

public class ImmersiveIntegrationCompatTest {
    @Test public void rotatesAndMirrorsWireConnectorAndMeTransformerMeta() {
        BlockWireConnector connector = new BlockWireConnector();
        assertEquals(5, BlockMetaTransform.transform(connector, 2, 'Y'));
        assertEquals(0, BlockMetaTransform.transform(connector, 1, 'y'));
        assertEquals(4, BlockMetaTransform.transform(connector, 5, 'x'));

        BlockMETransformer transformer = new BlockMETransformer();
        assertEquals(5, BlockMetaTransform.transform(transformer, 2, 'Y'));
        assertEquals(8 | 5, BlockMetaTransform.transform(transformer, 8 | 2, 'Y'));
        assertEquals(8 | 4, BlockMetaTransform.transform(transformer, 8 | 5, 'x'));
    }

    @Test public void rotatesAndMirrorsIndustrialCokeOvenOffset() {
        TileFacingAdapter adapter = new TileFacingAdapter();
        TileIndustrialCokeOven oven = new TileIndustrialCokeOven();
        assertTrue(adapter.supports(oven));

        NBTTagCompound tag = new NBTTagCompound();
        tag.setIntArray("offset", new int[] {1, 2, 3});
        adapter.transformNBT(oven, tag, 'Y');
        assertArrayEquals(new int[] {-3, 2, 1}, tag.getIntArray("offset"));

        adapter.transformNBT(oven, tag, 'x');
        assertArrayEquals(new int[] {3, 2, 1}, tag.getIntArray("offset"));
    }

    @Test public void rotatesAndMirrorsItemRobinSides() {
        TileFacingAdapter adapter = new TileFacingAdapter();
        TileItemRobin robin = new TileItemRobin();
        assertTrue(adapter.supports(robin));

        NBTTagCompound tag = new NBTTagCompound();
        tag.setIntArray("sideCount", new int[] {0, 1, 2, 3, 4, 5});
        tag.setInteger("currentSide", 2);
        NBTTagCompound buffered = new NBTTagCompound();
        buffered.setInteger("side", 2);
        NBTTagList items = new NBTTagList();
        items.appendTag(buffered);
        tag.setTag("items", items);
        adapter.transformNBT(robin, tag, 'Y');
        assertArrayEquals(new int[] {0, 1, 4, 5, 3, 2}, tag.getIntArray("sideCount"));
        assertEquals(5, tag.getInteger("currentSide"));
        assertEquals(5, tag.getTagList("items", 10).getCompoundTagAt(0).getInteger("side"));
    }

    @Test public void rotatesAndMirrorsWallConnectorSideStacks() {
        TileFacingAdapter adapter = new TileFacingAdapter();
        TileWallConnector wall = new TileWallConnector();
        assertTrue(adapter.supports(wall));

        NBTTagCompound entry = new NBTTagCompound();
        entry.setByte("Side", (byte) 2);
        NBTTagList stacks = new NBTTagList();
        stacks.appendTag(entry);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("SideStacks", stacks);

        adapter.transformNBT(wall, tag, 'Y');
        assertEquals((byte) 5, tag.getTagList("SideStacks", 10).getCompoundTagAt(0).getByte("Side"));

        adapter.transformNBT(wall, tag, 'x');
        assertEquals((byte) 4, tag.getTagList("SideStacks", 10).getCompoundTagAt(0).getByte("Side"));
    }
}
