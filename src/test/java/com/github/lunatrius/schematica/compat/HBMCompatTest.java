package com.github.lunatrius.schematica.compat;

import com.github.lunatrius.schematica.world.schematic.BlockMetaTransform;
import com.hbm.blocks.BlockDummyable;
import com.hbm.blocks.network.BlockCraneBase;
import com.hbm.tileentity.TileEntityLoadedBase;
import com.hbm.tileentity.network.TileEntityCraneBase;
import com.hbm.tileentity.network.TileEntityPylonBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;
import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class HBMCompatTest {
    @Test
    public void bufPacketAdapterCapturesAndRestoresState() throws Exception {
        HBMVisualAdapter adapter = new HBMVisualAdapter();
        TileEntityLoadedBase source = new TileEntityLoadedBase();
        source.energy = 123456;
        source.active = true;

        assertTrue(adapter.supports(source));
        assertTrue(adapter.replacesDescriptionPacket(source));

        NBTTagCompound data = adapter.capture(source);
        assertNotNull(data);

        TileEntityLoadedBase target = new TileEntityLoadedBase();
        adapter.restore(target, data);
        assertEquals(123456, target.energy);
        assertTrue(target.active);
    }

    @Test
    public void dummyableFillerDetectionAndSafeRemoval() throws Exception {
        BlockDummyable dummy = new BlockDummyable();
        assertTrue(HBMVisualAdapter.isDummyFiller(dummy, 0));
        assertTrue(HBMVisualAdapter.isDummyFiller(dummy, 5));
        assertTrue(HBMVisualAdapter.isDummyFiller(dummy, 6));
        assertTrue(HBMVisualAdapter.isDummyFiller(dummy, 11));
        assertFalse(HBMVisualAdapter.isDummyFiller(dummy, 12));
        assertFalse(HBMVisualAdapter.isDummyFiller(dummy, 15));

        BlockDummyable.safeRem = false;
        boolean[] observed = new boolean[1];
        HBMVisualAdapter.withSafeDummyRemoval(BlockDummyable.class.getField("safeRem"), () -> observed[0] = BlockDummyable.safeRem);
        assertTrue(observed[0]);
        assertFalse(BlockDummyable.safeRem);
    }

    @Test
    public void dummyableAndCraneMetaTransform() {
        BlockDummyable dummy = new BlockDummyable();
        assertEquals(ForgeDirection.EAST.ordinal() + 10, BlockMetaTransform.transform(dummy, ForgeDirection.NORTH.ordinal() + 10, 'Y'));
        assertEquals(ForgeDirection.SOUTH.ordinal() + 10, BlockMetaTransform.transform(dummy, ForgeDirection.NORTH.ordinal() + 10, 'z'));
        assertEquals(ForgeDirection.EAST.ordinal() + 6, BlockMetaTransform.transform(dummy, ForgeDirection.NORTH.ordinal() + 6, 'Y'));
        assertEquals(ForgeDirection.EAST.ordinal(), BlockMetaTransform.transform(dummy, ForgeDirection.NORTH.ordinal(), 'Y'));
        assertEquals(ForgeDirection.UP.ordinal(), BlockMetaTransform.transform(dummy, ForgeDirection.UP.ordinal(), 'Y'));

        BlockCraneBase crane = new BlockCraneBase();
        assertEquals(ForgeDirection.EAST.ordinal(), BlockMetaTransform.transform(crane, ForgeDirection.NORTH.ordinal(), 'Y'));
        assertEquals(ForgeDirection.DOWN.ordinal(), BlockMetaTransform.transform(crane, ForgeDirection.UP.ordinal(), 'y'));
    }

    @Test
    public void craneOutputOverrideRotatesInTileFacingAdapter() {
        TileFacingAdapter adapter = new TileFacingAdapter();
        TileEntityCraneBase tile = new TileEntityCraneBase();
        assertTrue(adapter.supports(tile));

        NBTTagCompound tag = new NBTTagCompound();
        tag.setByte("CraneOutputOverride", (byte) ForgeDirection.NORTH.ordinal());
        adapter.transformNBT(tile, tag, 'Y');
        assertEquals((byte) ForgeDirection.EAST.ordinal(), tag.getByte("CraneOutputOverride"));
    }

    @Test
    public void pylonConnectionCoordinatesCaptureRotateAndPaste() {
        TileEntityPylonBase pylon = new TileEntityPylonBase();
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("x", 10);
        tag.setInteger("y", 64);
        tag.setInteger("z", 20);
        tag.setInteger("conCount", 2);
        tag.setIntArray("con0", new int[] {12, 64, 20});
        tag.setIntArray("con1", new int[] {10, 66, 23});

        CoordinateLinks.capture(pylon, tag, 10, 64, 20);
        assertArrayEquals(new int[] {2, 0, 0}, tag.getIntArray("con0"));
        assertArrayEquals(new int[] {0, 2, 3}, tag.getIntArray("con1"));

        CoordinateLinks.transform(pylon, tag, 'Y', 5, 5, 5);
        assertArrayEquals(new int[] {4, 0, 2}, tag.getIntArray("con0"));
        assertArrayEquals(new int[] {1, 2, 0}, tag.getIntArray("con1"));

        tag.setInteger("x", 0);
        tag.setInteger("y", 0);
        tag.setInteger("z", 0);
        CoordinateLinks.paste(CoordinateLinks.specs(TileEntityPylonBase.class), tag, 100, 70, 200, 0);
        assertArrayEquals(new int[] {104, 70, 202}, tag.getIntArray("con0"));
        assertArrayEquals(new int[] {101, 72, 200}, tag.getIntArray("con1"));
    }
}
