package com.github.lunatrius.schematica.compat;

import com.github.lunatrius.schematica.world.schematic.BlockMetaTransform;
import com.xcompwiz.mystcraft.block.BlockBookReceptacle;
import com.xcompwiz.mystcraft.block.BlockWritingDesk;
import com.xcompwiz.mystcraft.tileentity.TileEntityBookRotateable;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagShort;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class MystcraftCompatTest {
    @Test
    public void mystcraftBlocksAndRotateableTilesTransform() {
        BlockWritingDesk desk = new BlockWritingDesk();
        assertEquals(1, BlockMetaTransform.transform(desk, 0, 'Y'));
        assertEquals(9, BlockMetaTransform.transform(desk, 8, 'Y'));
        assertEquals(2, BlockMetaTransform.transform(desk, 0, 'z'));

        BlockBookReceptacle receptacle = new BlockBookReceptacle();
        assertEquals(5, BlockMetaTransform.transform(receptacle, 2, 'Y'));
        assertEquals(1, BlockMetaTransform.transform(receptacle, 1, 'Y'));

        TileFacingAdapter adapter = new TileFacingAdapter();
        NBTTagCompound tag = new NBTTagCompound();
        tag.setShort("Yaw", (short) 90);
        adapter.transformNBT(new TileEntityBookRotateable(), tag, 'Y');
        assertTrue(tag.getTag("Yaw") instanceof NBTTagShort);
        assertEquals((short) 180, tag.getShort("Yaw"));
    }
}
