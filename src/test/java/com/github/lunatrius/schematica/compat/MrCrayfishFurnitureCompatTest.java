package com.github.lunatrius.schematica.compat;

import com.github.lunatrius.schematica.world.schematic.BlockMetaTransform;
import com.mrcrayfish.furniture.blocks.BlockChair;
import com.mrcrayfish.furniture.tileentity.TileEntityMailBox;
import com.mrcrayfish.furniture.tileentity.TileEntityPlate;
import net.minecraft.nbt.NBTTagCompound;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

public class MrCrayfishFurnitureCompatTest {
    @Test
    public void furnitureBlockMetadataRotatesAndMirrors() {
        BlockChair chair = new BlockChair();
        assertEquals(1, BlockMetaTransform.transform(chair, 0, 'Y'));
        assertEquals(2, BlockMetaTransform.transform(chair, 1, 'Y'));
        assertEquals(2, BlockMetaTransform.transform(chair, 0, 'z'));
        assertEquals(3, BlockMetaTransform.transform(chair, 1, 'x'));
    }

    @Test
    public void plateRotationTransformsAndMailboxOwnerSanitized() {
        TileFacingAdapter adapter = new TileFacingAdapter();
        TileEntityPlate plate = new TileEntityPlate();
        NBTTagCompound plateTag = new NBTTagCompound();
        plateTag.setInteger("Rotation", 0);
        adapter.transformNBT(plate, plateTag, 'Y');
        assertEquals(1, plateTag.getInteger("Rotation"));

        NBTTagCompound mailTag = new NBTTagCompound();
        mailTag.setString("OwnerUUID", "00000000-0000-0000-0000-000000000001");
        mailTag.setString("OwnerName", "Someone");
        mailTag.setBoolean("Locked", true);
        TileNBTCompat.sanitizeModCopy(TileEntityMailBox.class, mailTag);
        assertFalse(mailTag.hasKey("OwnerUUID"));
        assertFalse(mailTag.hasKey("OwnerName"));
        assertFalse(mailTag.getBoolean("Locked"));
    }
}
