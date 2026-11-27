package com.github.lunatrius.schematica.compat;

import com.github.lunatrius.schematica.world.schematic.BlockMetaTransform;
import nc.block.generator.BlockFissionReactor;
import nc.block.machine.BlockMachine;
import net.minecraftforge.common.util.ForgeDirection;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class NuclearCraftCompatTest {
    @Test
    public void machineAndFissionReactorMetadataTransforms() {
        BlockMachine machine = new BlockMachine();
        assertEquals(ForgeDirection.EAST.ordinal(), BlockMetaTransform.transform(machine, ForgeDirection.NORTH.ordinal(), 'Y'));
        assertEquals(ForgeDirection.SOUTH.ordinal(), BlockMetaTransform.transform(machine, ForgeDirection.NORTH.ordinal(), 'z'));

        BlockFissionReactor fission = new BlockFissionReactor();
        assertEquals(ForgeDirection.EAST.ordinal(), BlockMetaTransform.transform(fission, ForgeDirection.NORTH.ordinal(), 'Y'));
        assertEquals(ForgeDirection.WEST.ordinal(), BlockMetaTransform.transform(fission, ForgeDirection.EAST.ordinal(), 'x'));
    }
}
