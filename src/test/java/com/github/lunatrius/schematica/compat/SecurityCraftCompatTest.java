package com.github.lunatrius.schematica.compat;

import java.util.UUID;

import com.github.lunatrius.schematica.world.schematic.BlockMetaTransform;
import net.geforcemods.securitycraft.blocks.BlockKeypad;
import net.geforcemods.securitycraft.blocks.BlockSecurityCamera;
import net.geforcemods.securitycraft.tileentity.TileEntityFrame;
import net.geforcemods.securitycraft.tileentity.TileEntityOwnable;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

public class SecurityCraftCompatTest {
    @Test
    public void ownableSanitizationReassignsForeignOwner() {
        UUID original = UUID.fromString("11111111-1111-1111-1111-111111111111");
        UUID paster = UUID.fromString("22222222-2222-2222-2222-222222222222");

        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("owner", "Alice");
        tag.setString("ownerUUID", original.toString());

        TileNBTCompat.sanitizeSecurityCraftOwner(TileEntityOwnable.class, tag, paster);
        assertEquals(paster.toString(), tag.getString("ownerUUID"));
        assertFalse(tag.hasKey("owner"));

        NBTTagCompound cleared = new NBTTagCompound();
        cleared.setString("owner", "Alice");
        cleared.setString("ownerUUID", original.toString());
        TileNBTCompat.sanitizeSecurityCraftOwner(TileEntityOwnable.class, cleared, null);
        assertFalse(cleared.hasKey("ownerUUID"));
        assertFalse(cleared.hasKey("owner"));

        NBTTagCompound legacy = new NBTTagCompound();
        legacy.setString("owner", "Alice");
        TileNBTCompat.sanitizeSecurityCraftOwner(TileEntityOwnable.class, legacy, paster);
        assertEquals(paster.toString(), legacy.getString("ownerUUID"));
        assertFalse(legacy.hasKey("owner"));
    }

    @Test
    public void frameCameraLocationCapturesRotatesAndPastes() {
        TileEntityFrame frame = new TileEntityFrame();
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("x", 10);
        tag.setInteger("y", 64);
        tag.setInteger("z", 20);
        tag.setString("cameraLoc", "12  65 20 0");

        CoordinateLinks.capture(frame, tag, 10, 64, 20);
        assertEquals("2 1 0 0", tag.getString("cameraLoc"));

        CoordinateLinks.transform(frame, tag, 'Y', 5, 5, 5);
        assertEquals("4 1 2 0", tag.getString("cameraLoc"));

        tag.setInteger("x", 0);
        tag.setInteger("y", 0);
        tag.setInteger("z", 0);
        CoordinateLinks.paste(CoordinateLinks.specs(TileEntityFrame.class), tag, 100, 70, 200, 1);
        assertEquals("104 71 202 1", tag.getString("cameraLoc"));
    }

    @Test
    public void keypadAndCameraMetadataTransforms() {
        BlockKeypad keypad = new BlockKeypad();
        assertEquals(ForgeDirection.EAST.ordinal(), BlockMetaTransform.transform(keypad, ForgeDirection.NORTH.ordinal(), 'Y'));

        BlockSecurityCamera camera = new BlockSecurityCamera();
        assertEquals(1, BlockMetaTransform.transform(camera, 4, 'Y'));
    }
}
