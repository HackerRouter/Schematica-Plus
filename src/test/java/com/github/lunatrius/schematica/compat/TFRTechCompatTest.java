package com.github.lunatrius.schematica.compat;

import com.github.lunatrius.schematica.world.schematic.BlockMetaTransform;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;
import org.junit.Test;
import ua.pp.shurgent.tfctech.blocks.devices.BlockWireDrawBench;
import ua.pp.shurgent.tfctech.tileentities.TEInductionSmelter;
import ua.pp.shurgent.tfctech.tileentities.TELatexExtractor;
import ua.pp.shurgent.tfctech.tileentities.TEModuleBase;

import static org.junit.Assert.assertEquals;

public class TFRTechCompatTest {
    @Test
    public void deviceRotationsAndModuleSideConfigTransform() {
        TileFacingAdapter adapter = new TileFacingAdapter();

        TEInductionSmelter smelter = new TEInductionSmelter();
        NBTTagCompound smelterTag = new NBTTagCompound();
        smelterTag.setByte("rotation", (byte) 0);
        adapter.transformNBT(smelter, smelterTag, 'Y');
        assertEquals((byte) 1, smelterTag.getByte("rotation"));

        TELatexExtractor extractor = new TELatexExtractor();
        NBTTagCompound extractorTag = new NBTTagCompound();
        extractorTag.setByte("rotation", (byte) 2);
        adapter.transformNBT(extractor, extractorTag, 'z');
        assertEquals((byte) 0, extractorTag.getByte("rotation"));

        TEModuleBase module = new TEModuleBase();
        NBTTagCompound moduleTag = new NBTTagCompound();
        int[] config = new int[6];
        config[ForgeDirection.NORTH.ordinal()] = 3;
        moduleTag.setIntArray("sideConfig", config);
        adapter.transformNBT(module, moduleTag, 'Y');
        assertEquals(0, moduleTag.getIntArray("sideConfig")[ForgeDirection.NORTH.ordinal()]);
        assertEquals(3, moduleTag.getIntArray("sideConfig")[ForgeDirection.EAST.ordinal()]);

        BlockWireDrawBench bench = new BlockWireDrawBench();
        assertEquals(9, BlockMetaTransform.transform(bench, 8, 'Y'));
        assertEquals(2, BlockMetaTransform.transform(bench, 0, 'z'));
    }
}
