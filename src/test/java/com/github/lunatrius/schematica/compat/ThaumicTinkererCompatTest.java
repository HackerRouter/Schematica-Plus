package com.github.lunatrius.schematica.compat;

import java.lang.reflect.Method;
import java.util.BitSet;

import net.minecraft.block.Block;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.material.Material;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import org.junit.BeforeClass;
import org.junit.Test;
import thaumic.tinkerer.common.block.tile.TileCamo;
import thaumic.tinkerer.common.block.tile.TileGolemConnector;
import thaumic.tinkerer.common.block.tile.kami.TileWarpGate;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

public class ThaumicTinkererCompatTest {
    private static final class TestBaseBlock extends Block {
        TestBaseBlock() {
            super(Material.rock);
        }
    }

    private static final class TestStairsBlock extends BlockStairs {
        TestStairsBlock() {
            super(new TestBaseBlock(), 0);
        }
    }

    @BeforeClass
    public static void registerTestBlock() throws Exception {
        if (Block.getBlockFromName("test:tt_camo_stairs") == null) {
            Method add = Block.blockRegistry.getClass().getDeclaredMethod("add", int.class, String.class, Object.class, BitSet.class);
            add.setAccessible(true);
            add.invoke(Block.blockRegistry, 4065, "test:tt_camo_stairs", new TestStairsBlock(), new BitSet());
        }
        if (Block.getBlockFromName("test:tt_camo_plain") == null) {
            Method add = Block.blockRegistry.getClass().getDeclaredMethod("add", int.class, String.class, Object.class, BitSet.class);
            add.setAccessible(true);
            add.invoke(Block.blockRegistry, 4066, "test:tt_camo_plain", new TestBaseBlock(), new BitSet());
        }
    }

    @Test
    public void tileCamoMetadataTransformsOnRotateAndMirror() {
        TileFacingAdapter adapter = new TileFacingAdapter();
        TileCamo tile = new TileCamo();

        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("camo", "test:tt_camo_stairs");
        tag.setInteger("camoMeta", 0);

        adapter.transformNBT(tile, tag, 'Y');
        assertEquals(2, tag.getInteger("camoMeta"));

        adapter.transformNBT(tile, tag, 'z');
        assertEquals(3, tag.getInteger("camoMeta"));

        NBTTagCompound plain = new NBTTagCompound();
        plain.setString("camo", "test:tt_camo_plain");
        plain.setInteger("camoMeta", 5);
        adapter.transformNBT(tile, plain, 'Y');
        assertEquals(5, plain.getInteger("camoMeta"));
    }

    @Test
    public void golemConnectorUuidSanitizedOnCopy() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setLong("UUIDMost", 123456L);
        tag.setLong("UUIDLeast", 789012L);
        TileNBTCompat.sanitizeModCopy(TileGolemConnector.class, tag);
        assertFalse(tag.hasKey("UUIDMost"));
        assertFalse(tag.hasKey("UUIDLeast"));
    }

    @Test
    public void warpGateSkyPearlCoordinatesRemapSameDimension() {
        NBTTagCompound pearlSameDim = new NBTTagCompound();
        NBTTagCompound sameTag = new NBTTagCompound();
        sameTag.setInteger("x", 10);
        sameTag.setInteger("y", 64);
        sameTag.setInteger("z", 20);
        sameTag.setInteger("dim", 0);
        pearlSameDim.setTag("tag", sameTag);

        NBTTagCompound pearlOtherDim = new NBTTagCompound();
        NBTTagCompound otherTag = new NBTTagCompound();
        otherTag.setInteger("x", 10);
        otherTag.setInteger("y", 64);
        otherTag.setInteger("z", 20);
        otherTag.setInteger("dim", -1);
        pearlOtherDim.setTag("tag", otherTag);

        NBTTagList items = new NBTTagList();
        items.appendTag(pearlSameDim);
        items.appendTag(pearlOtherDim);

        NBTTagCompound root = new NBTTagCompound();
        root.setTag("Items", items);
        root.setInteger(CoordinateLinks.MARKER, 0);

        CoordinateLinks.paste(CoordinateLinks.rulesFor(TileWarpGate.class.getName()), root, 100, 10, -50, 2);

        NBTTagCompound movedSame = root.getTagList("Items", 10).getCompoundTagAt(0).getCompoundTag("tag");
        assertEquals(110, movedSame.getInteger("x"));
        assertEquals(74, movedSame.getInteger("y"));
        assertEquals(-30, movedSame.getInteger("z"));
        assertEquals(2, movedSame.getInteger("dim"));

        NBTTagCompound keptOther = root.getTagList("Items", 10).getCompoundTagAt(1).getCompoundTag("tag");
        assertEquals(10, keptOther.getInteger("x"));
        assertEquals(64, keptOther.getInteger("y"));
        assertEquals(20, keptOther.getInteger("z"));
        assertEquals(-1, keptOther.getInteger("dim"));
    }
}
