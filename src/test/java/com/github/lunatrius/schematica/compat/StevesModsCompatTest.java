package com.github.lunatrius.schematica.compat;

import com.github.lunatrius.schematica.world.schematic.BlockMetaTransform;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.ForgeDirection;
import org.junit.Test;
import vswe.production.block.BlockTable;
import vswe.stevescarts.TileEntities.TileEntityDistributor;
import vswe.stevesfactory.blocks.TileEntityCamouflage;

import static org.junit.Assert.assertEquals;

public class StevesModsCompatTest {
    @Test
    public void sfmCamouflageSidesListAndCartsDistributorRotate() {
        TileFacingAdapter adapter = new TileFacingAdapter();

        NBTTagList sides = new NBTTagList();
        for (int i = 0; i < 6; i++) {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setInteger("Id", i == ForgeDirection.NORTH.ordinal() ? 1 : 0);
            sides.appendTag(entry);
        }
        NBTTagCompound camoTag = new NBTTagCompound();
        camoTag.setTag("Sides", sides);
        adapter.transformNBT(new TileEntityCamouflage(), camoTag, 'Y');
        NBTTagList rotatedSides = camoTag.getTagList("Sides", 10);
        assertEquals(1, rotatedSides.getCompoundTagAt(ForgeDirection.EAST.ordinal()).getInteger("Id"));
        assertEquals(0, rotatedSides.getCompoundTagAt(ForgeDirection.NORTH.ordinal()).getInteger("Id"));

        NBTTagCompound distTag = new NBTTagCompound();
        distTag.setInteger("Side2", 15);
        adapter.transformNBT(new TileEntityDistributor(), distTag, 'Y');
        assertEquals(15, distTag.getInteger("Side5"));

        BlockTable table = new BlockTable();
        assertEquals(1, BlockMetaTransform.transform(table, 0, 'Y'));
        assertEquals(2, BlockMetaTransform.transform(table, 0, 'z'));
    }
}
