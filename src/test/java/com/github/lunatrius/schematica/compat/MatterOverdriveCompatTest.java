package com.github.lunatrius.schematica.compat;

import com.github.lunatrius.schematica.world.schematic.BlockMetaTransform;
import matteroverdrive.blocks.includes.MOBlock;
import matteroverdrive.tile.TileEntityBoundingBox;
import matteroverdrive.tile.pipes.TileEntityPipe;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class MatterOverdriveCompatTest {
    @Test
    public void moBlockRotationTypesTransformMetadata() {
        MOBlock fourWay = new MOBlock(1);
        assertEquals(ForgeDirection.EAST.ordinal(), BlockMetaTransform.transform(fourWay, ForgeDirection.NORTH.ordinal(), 'Y'));

        MOBlock sixWay = new MOBlock(2);
        assertEquals(ForgeDirection.DOWN.ordinal(), BlockMetaTransform.transform(sixWay, ForgeDirection.UP.ordinal(), 'y'));

        MOBlock prevented = new MOBlock(-1);
        assertEquals(ForgeDirection.NORTH.ordinal(), BlockMetaTransform.transform(prevented, ForgeDirection.NORTH.ordinal(), 'Y'));
    }

    @Test
    public void boundingBoxLinksAndPipeConnectionsTransform() {
        TileEntityBoundingBox bbox = new TileEntityBoundingBox();
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("x", 10);
        tag.setInteger("y", 64);
        tag.setInteger("z", 20);
        tag.setInteger("bp_i", 12);
        tag.setInteger("bp_j", 64);
        tag.setInteger("bp_k", 20);
        tag.setByte("bp_dir", (byte) ForgeDirection.NORTH.ordinal());

        CoordinateLinks.capture(bbox, tag, 10, 64, 20);
        CoordinateLinks.transform(bbox, tag, 'Y', 5, 5, 5);
        assertEquals(4, tag.getInteger("bp_i"));
        assertEquals(0, tag.getInteger("bp_j"));
        assertEquals(2, tag.getInteger("bp_k"));

        TileFacingAdapter adapter = new TileFacingAdapter();
        adapter.transformNBT(bbox, tag, 'Y');
        assertEquals((byte) ForgeDirection.EAST.ordinal(), tag.getByte("bp_dir"));

        TileEntityPipe pipe = new TileEntityPipe();
        NBTTagCompound pipeTag = new NBTTagCompound();
        pipeTag.setInteger("Connections", ForgeDirection.NORTH.flag | ForgeDirection.UP.flag);
        adapter.transformNBT(pipe, pipeTag, 'Y');
        assertEquals(ForgeDirection.EAST.flag | ForgeDirection.UP.flag, pipeTag.getInteger("Connections"));
    }
}
