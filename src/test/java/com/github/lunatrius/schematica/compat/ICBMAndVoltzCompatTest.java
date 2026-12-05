package com.github.lunatrius.schematica.compat;

import com.builtbroken.mc.prefab.tile.Tile;
import icbm.classic.content.machines.launcher.TileLauncherPrefab;
import net.minecraft.nbt.NBTTagCompound;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

public class ICBMAndVoltzCompatTest {
    @Test
    public void icbmLauncherTargetRemapsAndVoltzOwnerSanitized() {
        NBTTagCompound target = new NBTTagCompound();
        target.setDouble("x", 10.0);
        target.setDouble("y", 64.0);
        target.setDouble("z", 20.0);
        NBTTagCompound root = new NBTTagCompound();
        root.setTag("target", target);
        root.setInteger(CoordinateLinks.MARKER, 0);

        CoordinateLinks.paste(CoordinateLinks.rulesFor(TileLauncherPrefab.class.getName()), root, 100, 5, -30, 0);
        NBTTagCompound moved = root.getCompoundTag("target");
        assertEquals(110.0, moved.getDouble("x"), 0.001);
        assertEquals(69.0, moved.getDouble("y"), 0.001);
        assertEquals(-10.0, moved.getDouble("z"), 0.001);

        NBTTagCompound ownerTag = new NBTTagCompound();
        ownerTag.setLong("tileOwnerMostSigBit", 111L);
        ownerTag.setLong("tileOwnerLeastSigBit", 222L);
        ownerTag.setString("tileOwnerUsername", "PlayerOne");
        TileNBTCompat.sanitizeModCopy(Tile.class, ownerTag);
        assertFalse(ownerTag.hasKey("tileOwnerMostSigBit"));
        assertFalse(ownerTag.hasKey("tileOwnerLeastSigBit"));
        assertFalse(ownerTag.hasKey("tileOwnerUsername"));
    }
}
