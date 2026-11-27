package com.github.lunatrius.schematica.compat;

import java.util.BitSet;

import com.bioxx.tfc.Blocks.Devices.BlockAnvil;
import com.bioxx.tfc.Blocks.Devices.BlockBellows;
import com.bioxx.tfc.TileEntities.TEBarrel;
import com.bioxx.tfc.TileEntities.TEDetailed;
import com.bioxx.tfc.TileEntities.TEStand;
import com.github.lunatrius.schematica.world.schematic.BlockMetaTransform;
import net.minecraft.nbt.NBTTagCompound;
import org.junit.Test;
import udary.tfcudarymod.tileentities.devices.TileEntityAnodisingVessel;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class TFCCompatTest {
    @Test
    public void networkTileCapturesAndRestoresInitPacketIncludingUdarySubclasses() throws Exception {
        TFCVisualAdapter adapter = new TFCVisualAdapter();
        TileEntityAnodisingVessel source = new TileEntityAnodisingVessel();
        source.barrelType = 5;

        assertTrue(adapter.supports(source));
        assertTrue(adapter.replacesDescriptionPacket(source));

        NBTTagCompound captured = adapter.capture(source);
        assertNotNull(captured);

        TileEntityAnodisingVessel target = new TileEntityAnodisingVessel();
        adapter.restore(target, captured);
        assertEquals(5, target.barrelType);
    }

    @Test
    public void detailedVoxelGridRotatesInNbtAndPreview() throws Exception {
        TFCVisualAdapter adapter = new TFCVisualAdapter();
        TEDetailed tile = new TEDetailed();
        assertTrue(adapter.transformsNBT(tile));

        BitSet voxels = new BitSet(512);
        voxels.set((1 * 8 + 2) * 8 + 3);
        tile.data = (BitSet) voxels.clone();

        NBTTagCompound tag = new NBTTagCompound();
        tag.setByteArray("data", TFCVisualAdapter.toBigEndianBytes(voxels));
        adapter.transformNBT(tile, tag, 'Y');

        BitSet rotated = TFCVisualAdapter.fromBigEndianBytes(tag.getByteArray("data"), 512);
        assertFalse(rotated.get((1 * 8 + 2) * 8 + 3));
        assertTrue(rotated.get((5 * 8 + 1) * 8 + 3));

        adapter.transformPreview(tile, 'Y');
        assertTrue(tile.data.get((5 * 8 + 1) * 8 + 3));
        assertFalse(tile.data.get((1 * 8 + 2) * 8 + 3));
    }

    @Test
    public void tfcTileFacingsAndBlockMetadataTransform() {
        TileFacingAdapter adapter = new TileFacingAdapter();

        TEBarrel barrel = new TEBarrel();
        NBTTagCompound barrelTag = new NBTTagCompound();
        barrelTag.setByte("rotation", (byte) 0);
        adapter.transformNBT(barrel, barrelTag, 'Y');
        assertEquals((byte) 1, barrelTag.getByte("rotation"));

        TEStand stand = new TEStand();
        NBTTagCompound standTag = new NBTTagCompound();
        standTag.setFloat("yaw", 90.0f);
        adapter.transformNBT(stand, standTag, 'Y');
        assertEquals(180.0f, standTag.getFloat("yaw"), 0.01f);

        BlockAnvil anvil = new BlockAnvil();
        assertEquals(10, BlockMetaTransform.transform(anvil, 2, 'Y'));
        assertEquals(2, BlockMetaTransform.transform(anvil, 10, 'Y'));

        BlockBellows bellows = new BlockBellows();
        assertEquals(1, BlockMetaTransform.transform(bellows, 0, 'Y'));
    }
}
