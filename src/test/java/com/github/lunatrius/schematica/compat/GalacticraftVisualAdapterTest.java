package com.github.lunatrius.schematica.compat;

import cpw.mods.fml.relauncher.Side;
import micdoodle8.mods.galacticraft.core.tile.TileEntityAdvanced;
import net.minecraft.nbt.NBTTagCompound;
import org.junit.Test;
import static org.junit.Assert.*;

public class GalacticraftVisualAdapterTest {
    public static class UpstreamTile extends TileEntityAdvanced {
        @micdoodle8.mods.miccore.Annotations.NetworkedField(targetSide = Side.CLIENT)
        public int solarStrength = 9;
        @micdoodle8.mods.miccore.Annotations.NetworkedField(targetSide = Side.CLIENT)
        public boolean disabled = true;
        @micdoodle8.mods.miccore.Annotations.NetworkedField(targetSide = Side.SERVER)
        public int serverOnly = 77;
    }

    public static class GtnhTile extends TileEntityAdvanced {
        @micdoodle8.mods.galacticraft.core.util.Annotations.NetworkedField(targetSide = Side.CLIENT)
        public float currentAngle = 112.5F;
        @micdoodle8.mods.galacticraft.core.util.Annotations.NetworkedField(targetSide = Side.SERVER)
        public int serverOnly = 55;
    }

    @Test public void capturesAndRestoresUpstreamMiccoreNetworkedFields() throws Exception {
        GalacticraftVisualAdapter adapter = new GalacticraftVisualAdapter();
        UpstreamTile source = new UpstreamTile();
        assertTrue(adapter.supports(source));
        NBTTagCompound tag = adapter.capture(source);
        UpstreamTile target = new UpstreamTile();
        target.solarStrength = 0;
        target.disabled = false;
        target.serverOnly = 12;
        adapter.restore(target, tag);
        assertEquals(9, target.solarStrength);
        assertTrue(target.disabled);
        assertEquals(12, target.serverOnly);
    }

    @Test public void capturesAndRestoresGtnhNetworkedFields() throws Exception {
        GalacticraftVisualAdapter adapter = new GalacticraftVisualAdapter();
        GtnhTile source = new GtnhTile();
        assertTrue(adapter.supports(source));
        NBTTagCompound tag = adapter.capture(source);
        GtnhTile target = new GtnhTile();
        target.currentAngle = 0.0F;
        target.serverOnly = 3;
        adapter.restore(target, tag);
        assertEquals(112.5F, target.currentAngle, 0.0F);
        assertEquals(3, target.serverOnly);
    }
}
