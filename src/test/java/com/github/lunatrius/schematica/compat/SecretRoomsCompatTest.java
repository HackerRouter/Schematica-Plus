package com.github.lunatrius.schematica.compat;

import com.github.abrarsyed.secretroomsmod.blocks.BlockCamoStair;
import com.github.abrarsyed.secretroomsmod.blocks.BlockCamoTrapDoor;
import com.github.abrarsyed.secretroomsmod.blocks.BlockOneWay;
import com.github.abrarsyed.secretroomsmod.blocks.TileEntityCamo;
import com.github.lunatrius.schematica.world.schematic.BlockMetaTransform;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class SecretRoomsCompatTest {
    @Test
    public void camoVisualAdapterCapturesAndRestoresState() {
        SecretRoomsVisualAdapter adapter = new SecretRoomsVisualAdapter();
        TileEntityCamo source = new TileEntityCamo();
        source.xCoord = 1;
        source.yCoord = 2;
        source.zCoord = 3;
        source.copyBlock = "minecraft:stone";
        source.isCamo[ForgeDirection.NORTH.ordinal()] = true;

        assertTrue(adapter.supports(source));
        assertTrue(adapter.replacesDescriptionPacket(source));

        NBTTagCompound captured = adapter.capture(source);
        assertNotNull(captured);

        TileEntityCamo target = new TileEntityCamo();
        target.xCoord = 10;
        target.yCoord = 20;
        target.zCoord = 30;
        adapter.restore(target, captured);
        assertEquals("minecraft:stone", target.copyBlock);
        assertTrue(target.isCamo[ForgeDirection.NORTH.ordinal()]);
        assertEquals(10, target.xCoord);
    }

    @Test
    public void camoSidesAndCamoBlockMetadataTransform() {
        TileFacingAdapter facing = new TileFacingAdapter();
        TileEntityCamo tile = new TileEntityCamo();
        NBTTagCompound tag = new NBTTagCompound();
        tag.setBoolean("isCamo" + ForgeDirection.NORTH.ordinal(), true);
        facing.transformNBT(tile, tag, 'Y');
        assertFalse(tag.hasKey("isCamo" + ForgeDirection.NORTH.ordinal()));
        assertTrue(tag.getBoolean("isCamo" + ForgeDirection.EAST.ordinal()));

        BlockOneWay oneWay = new BlockOneWay();
        assertEquals(ForgeDirection.EAST.ordinal(), BlockMetaTransform.transform(oneWay, ForgeDirection.NORTH.ordinal(), 'Y'));

        BlockCamoStair stair = new BlockCamoStair();
        assertEquals(2, BlockMetaTransform.transform(stair, 0, 'Y'));

        BlockCamoTrapDoor trapDoor = new BlockCamoTrapDoor();
        assertEquals(8, BlockMetaTransform.transform(trapDoor, 0, 'y'));
        assertEquals(3, BlockMetaTransform.transform(trapDoor, 0, 'Y'));
    }
}
