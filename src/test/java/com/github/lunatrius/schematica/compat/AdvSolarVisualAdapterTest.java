package com.github.lunatrius.schematica.compat;

import advsolar.common.tiles.TileEntityBase;
import advsolar.common.tiles.TileEntityMolecularTransformer;
import advsolar.common.tiles.TileEntityQGenerator;
import net.minecraft.nbt.NBTTagCompound;
import org.junit.Test;
import static org.junit.Assert.*;

public class AdvSolarVisualAdapterTest {
    @Test public void capturesRestoresAndTransformsQuantumGenerator() throws Exception {
        AdvSolarVisualAdapter adapter = new AdvSolarVisualAdapter();
        TileEntityQGenerator source = new TileEntityQGenerator();
        source.setTestFacing((short) 2);
        source.active = true;
        assertTrue(adapter.supports(source));
        NBTTagCompound tag = adapter.capture(source);
        TileEntityQGenerator preview = new TileEntityQGenerator();
        preview.setTestFacing((short) 5);
        preview.active = false;
        adapter.restore(preview, tag);
        assertEquals(2, preview.getFacing());
        assertTrue(preview.getActive());
        adapter.transformPreview(preview, 'Y');
        assertEquals(5, preview.getFacing());
        adapter.transformPreview(preview, 'x');
        assertEquals(4, preview.getFacing());
    }

    @Test public void capturesRestoresAndTransformsMolecularTransformer() throws Exception {
        AdvSolarVisualAdapter adapter = new AdvSolarVisualAdapter();
        TileEntityMolecularTransformer source = new TileEntityMolecularTransformer();
        source.setTestState((short) 3, true);
        NBTTagCompound tag = adapter.capture(source);
        TileEntityMolecularTransformer preview = new TileEntityMolecularTransformer();
        preview.setTestState((short) 2, false);
        adapter.restore(preview, tag);
        assertEquals(3, preview.getFacing());
        assertTrue(preview.isActive());
        assertTrue(preview.getPrevActiveState());
        adapter.transformPreview(preview, 'Y');
        assertEquals(4, preview.getFacing());
    }

    public static final class PersistentAdvSolarTile extends TileEntityBase {
        @Override
        public void writeToNBT(NBTTagCompound tag) {
            super.writeToNBT(tag);
            tag.setShort("facing", facing);
        }

        @Override
        public void readFromNBT(NBTTagCompound tag) {
            super.readFromNBT(tag);
            facing = tag.getShort("facing");
        }
    }

    @Test public void turnsSavedFacingAndAvoidsDoublePreviewRotation() {
        PersistentAdvSolarTile tile = new PersistentAdvSolarTile();
        tile.facing = 2;
        NBTTagCompound data = new NBTTagCompound();
        data.setShort("facing", (short) 2);
        VisualAdapters.transformNBT(tile, () -> data, 'Y');
        assertEquals((short) 5, data.getShort("facing"));
        VisualAdapters.transformNBT(tile, () -> data, 'x');
        assertEquals((short) 4, data.getShort("facing"));

        VisualAdapters.transformPreview(tile, 'Y');
        assertEquals((short) 5, tile.getFacing());
        assertEquals((short) 5, tile.prevFacing);
    }
}
