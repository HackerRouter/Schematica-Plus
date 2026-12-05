package com.github.lunatrius.schematica.compat;

import net.minecraft.nbt.NBTTagCompound;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class WRCBECompatTest {
    @Test
    public void wirelessPartStateRotatesAndPreservesActiveFlags() {
        NBTTagCompound part = new NBTTagCompound();
        int initial = 0x20 | (2 << 2) | 0;
        part.setByte("state", (byte) initial);

        MultipartTransforms.transformPart("wrcbe-tran", part, 'Y');
        int rotated = part.getByte("state") & 255;
        assertEquals(0x20, rotated & 0xE0);
        assertEquals(5, (rotated >> 2) & 7);
    }

    @Test
    public void wirelessPartOrientationComparisonIgnoresActiveBit() {
        NBTTagCompound a = new NBTTagCompound();
        a.setByte("state", (byte) (0x20 | (2 << 2) | 1));
        NBTTagCompound b = new NBTTagCompound();
        b.setByte("state", (byte) ((2 << 2) | 1));
        NBTTagCompound c = new NBTTagCompound();
        c.setByte("state", (byte) ((3 << 2) | 1));

        assertTrue(MultipartItems.sameOrientation("wrcbe-tran", a, b));
        assertFalse(MultipartItems.sameOrientation("wrcbe-tran", a, c));
        assertTrue(MultipartItems.sameOrientation("pr_gate", a, c));
    }
}
