package com.github.lunatrius.schematica.compat;

import io.endertech.tile.TileET;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class EnderTechCompatTest {
    @Test
    public void enderTechPacketSyncsAndOrientationRotates() throws Exception {
        EnderTechVisualAdapter visual = new EnderTechVisualAdapter();
        TileET source = new TileET();
        source.syncedValue = 9876;
        assertTrue(visual.supports(source));
        assertTrue(visual.replacesDescriptionPacket(source));

        NBTTagCompound captured = visual.capture(source);
        TileET target = new TileET();
        visual.restore(target, captured);
        assertEquals(9876, target.syncedValue);

        TileFacingAdapter facing = new TileFacingAdapter();
        NBTTagCompound tag = new NBTTagCompound();
        tag.setByte("orientation", (byte) ForgeDirection.NORTH.ordinal());
        facing.transformNBT(source, tag, 'Y');
        assertEquals((byte) ForgeDirection.EAST.ordinal(), tag.getByte("orientation"));
    }
}
