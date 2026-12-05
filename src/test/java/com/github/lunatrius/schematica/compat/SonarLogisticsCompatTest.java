package com.github.lunatrius.schematica.compat;

import com.github.lunatrius.schematica.world.schematic.BlockMetaTransform;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;
import org.junit.Test;
import sonar.core.common.block.SonarBlock;
import sonar.core.common.tileentity.TileEntitySonar;
import sonar.logistics.common.blocks.BlockDirectionalConnector;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class SonarLogisticsCompatTest {
    @Test
    public void syncTileCapturesAndRestoresSyncData() throws Exception {
        SonarVisualAdapter adapter = new SonarVisualAdapter();
        TileEntitySonar source = new TileEntitySonar();
        source.channel = 7;

        assertTrue(adapter.supports(source));
        assertTrue(adapter.replacesDescriptionPacket(source));

        NBTTagCompound captured = adapter.capture(source);
        assertNotNull(captured);

        TileEntitySonar target = new TileEntitySonar();
        adapter.restore(target, captured);
        assertEquals(7, target.channel);
    }

    @Test
    public void sonarBlockAndDirectionalConnectorMetadataTransforms() {
        SonarBlock oriented = new SonarBlock(true);
        assertEquals(ForgeDirection.EAST.ordinal(), BlockMetaTransform.transform(oriented, ForgeDirection.NORTH.ordinal(), 'Y'));

        SonarBlock fixed = new SonarBlock(false);
        assertEquals(ForgeDirection.NORTH.ordinal(), BlockMetaTransform.transform(fixed, ForgeDirection.NORTH.ordinal(), 'Y'));

        BlockDirectionalConnector connector = new BlockDirectionalConnector();
        assertEquals(ForgeDirection.DOWN.ordinal(), BlockMetaTransform.transform(connector, ForgeDirection.UP.ordinal(), 'y'));
        assertEquals(ForgeDirection.EAST.ordinal(), BlockMetaTransform.transform(connector, ForgeDirection.NORTH.ordinal(), 'Y'));
    }
}
