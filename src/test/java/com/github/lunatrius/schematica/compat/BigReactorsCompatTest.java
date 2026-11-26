package com.github.lunatrius.schematica.compat;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;

import erogenousbeef.bigreactors.common.tileentity.base.TileEntityBeefBase;
import erogenousbeef.core.multiblock.rectangular.PartPosition;
import erogenousbeef.core.multiblock.rectangular.RectangularMultiblockTileEntityBase;
import org.junit.Test;

import static org.junit.Assert.*;

public class BigReactorsCompatTest {
    @Test public void capturesRestoresAndTransformsMultiblockPartOutwardsAndPosition() throws Exception {
        BigReactorsVisualAdapter adapter = new BigReactorsVisualAdapter();
        RectangularMultiblockTileEntityBase source = new RectangularMultiblockTileEntityBase();
        source.outwards = ForgeDirection.NORTH;
        source.position = PartPosition.NorthFace;
        assertTrue(adapter.supports(source));
        assertFalse(adapter.replacesDescriptionPacket(source));

        NBTTagCompound captured = adapter.capture(source);
        assertNotNull(captured);

        RectangularMultiblockTileEntityBase target = new RectangularMultiblockTileEntityBase();
        adapter.restore(target, captured);
        assertEquals(ForgeDirection.NORTH, target.outwards);
        assertEquals(PartPosition.NorthFace, target.position);

        adapter.transformPreview(target, 'Y');
        assertEquals(ForgeDirection.EAST, target.outwards);
        assertEquals(PartPosition.EastFace, target.position);

        adapter.transformPreview(target, 'x');
        assertEquals(ForgeDirection.WEST, target.outwards);
        assertEquals(PartPosition.WestFace, target.position);
    }

    @Test public void preservesNonFacePartPositionOnTransform() throws Exception {
        BigReactorsVisualAdapter adapter = new BigReactorsVisualAdapter();
        RectangularMultiblockTileEntityBase frame = new RectangularMultiblockTileEntityBase();
        frame.outwards = ForgeDirection.UNKNOWN;
        frame.position = PartPosition.FrameCorner;

        adapter.transformPreview(frame, 'Y');
        assertEquals(ForgeDirection.UNKNOWN, frame.outwards);
        assertEquals(PartPosition.FrameCorner, frame.position);
    }

    @Test public void rotatesAndMirrorsBeefBaseFacing() {
        TileFacingAdapter adapter = new TileFacingAdapter();
        TileEntityBeefBase device = new TileEntityBeefBase();
        assertTrue(adapter.supports(device));

        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("facing", 2);
        adapter.transformNBT(device, tag, 'Y');
        assertEquals(5, tag.getInteger("facing"));

        adapter.transformNBT(device, tag, 'x');
        assertEquals(4, tag.getInteger("facing"));
    }
}
