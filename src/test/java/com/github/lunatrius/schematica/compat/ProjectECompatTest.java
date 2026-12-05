package com.github.lunatrius.schematica.compat;

import com.github.lunatrius.schematica.world.schematic.BlockMetaTransform;
import moze_intel.projecte.gameObjs.blocks.BlockDirection;
import moze_intel.projecte.gameObjs.tiles.TileEmcDirection;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class ProjectECompatTest {
    @Test
    public void projectEDirectionBlockAndTileRotate() {
        BlockDirection block = new BlockDirection();
        assertEquals(5, BlockMetaTransform.transform(block, 2, 'Y'));
        assertEquals(3, BlockMetaTransform.transform(block, 2, 'z'));

        TileFacingAdapter adapter = new TileFacingAdapter();
        NBTTagCompound tag = new NBTTagCompound();
        tag.setByte("Direction", (byte) ForgeDirection.NORTH.ordinal());
        adapter.transformNBT(new TileEmcDirection(), tag, 'Y');
        assertEquals((byte) ForgeDirection.EAST.ordinal(), tag.getByte("Direction"));
    }
}
