package com.github.lunatrius.schematica.compat;

import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import cofh.thermaldynamics.block.TileTDBase;
import cofh.thermalexpansion.block.TileReconfigurable;
import cofh.thermalexpansion.block.cache.TileCache;
import cofh.thermalexpansion.block.dynamo.TileDynamoBase;
import cofh.thermalexpansion.block.ender.TileTesseract;
import cofh.thermalexpansion.block.strongbox.TileStrongbox;
import org.junit.Test;

import static org.junit.Assert.*;

public class CoFHThermalCompatTest {
    @Test public void capturesAndRestoresCoFHTilePacketVisualState() throws Exception {
        CoFHVisualAdapter adapter = new CoFHVisualAdapter();
        TileReconfigurable source = new TileReconfigurable();
        source.xCoord = 10;
        source.yCoord = 64;
        source.zCoord = -20;
        source.facing = 5;
        source.isActive = true;
        source.sideCache = new byte[] {0, 1, 2, 3, 4, 5};
        assertTrue(adapter.supports(source));
        assertTrue(adapter.replacesDescriptionPacket(source));

        NBTTagCompound captured = adapter.capture(source);
        assertNotNull(captured);

        TileReconfigurable target = new TileReconfigurable();
        adapter.restore(target, captured);
        assertFalse(target.lastIsServer);
        assertEquals(5, target.facing);
        assertTrue(target.isActive);
        assertArrayEquals(new byte[] {0, 1, 2, 3, 4, 5}, target.sideCache);
    }

    @Test public void rotatesAndMirrorsThermalExpansionFacingAndSideCache() {
        TileFacingAdapter adapter = new TileFacingAdapter();
        TileReconfigurable machine = new TileReconfigurable();
        assertTrue(adapter.supports(machine));

        NBTTagCompound tag = new NBTTagCompound();
        tag.setByte("Facing", (byte) 2);
        tag.setByteArray("SideCache", new byte[] {0, 1, 2, 3, 4, 5});
        adapter.transformNBT(machine, tag, 'Y');
        assertEquals((byte) 5, tag.getByte("Facing"));
        assertArrayEquals(new byte[] {0, 1, 4, 5, 3, 2}, tag.getByteArray("SideCache"));

        adapter.transformNBT(machine, tag, 'x');
        assertEquals((byte) 4, tag.getByte("Facing"));
        assertArrayEquals(new byte[] {0, 1, 4, 5, 2, 3}, tag.getByteArray("SideCache"));

        for (TileEntity tile : new TileEntity[] {new TileDynamoBase(), new TileCache(), new TileStrongbox()}) {
            assertTrue(adapter.supports(tile));
            NBTTagCompound facingTag = new NBTTagCompound();
            facingTag.setByte("Facing", (byte) 2);
            adapter.transformNBT(tile, facingTag, 'Y');
            assertEquals((byte) 5, facingTag.getByte("Facing"));
        }
    }

    @Test public void rotatesThermalDynamicsDuctSidesAndPreviewNeighbors() throws Exception {
        TileTDBase duct = new TileTDBase();
        TileFacingAdapter facing = new TileFacingAdapter();
        assertTrue(facing.supports(duct));

        NBTTagCompound tag = new NBTTagCompound();
        NBTTagCompound servo = new NBTTagCompound();
        servo.setShort("id", (short) 2);
        tag.setTag("attachment2", servo);
        NBTTagCompound cover = new NBTTagCompound();
        cover.setString("block", "minecraft:stone");
        tag.setTag("facade4", cover);
        tag.setByte("conTypes2", (byte) 1);
        facing.transformNBT(duct, tag, 'Y');

        assertFalse(tag.hasKey("attachment2"));
        assertEquals((short) 2, tag.getCompoundTag("attachment5").getShort("id"));
        assertFalse(tag.hasKey("facade4"));
        assertEquals("minecraft:stone", tag.getCompoundTag("facade2").getString("block"));
        assertFalse(tag.hasKey("conTypes2"));
        assertEquals((byte) 1, tag.getByte("conTypes5"));

        TileEntity.addMapping(TileTDBase.class, "thermaldynamics.Duct");
        duct.neighborTypes = new String[] {"NONE", "NONE", "MULTIBLOCK", "NONE", "OUTPUT", "NONE"};
        duct.attachmentIds[2] = 7;
        VisualAdapters.transformPreview(duct, 'Y');
        assertEquals("MULTIBLOCK", duct.neighborTypes[5]);
        assertEquals("OUTPUT", duct.neighborTypes[2]);
        assertEquals((short) 0, duct.attachmentIds[2]);
        assertEquals((short) 7, duct.attachmentIds[5]);
        assertTrue(duct.recalcCalled);
    }

    @Test public void sanitizesForeignCoFHSecurityAndTesseractFrequencyOnPaste() {
        UUID owner = UUID.fromString("11111111-1111-1111-1111-111111111111");
        UUID other = UUID.fromString("22222222-2222-2222-2222-222222222222");

        NBTTagCompound own = new NBTTagCompound();
        own.setByte("Access", (byte) 2);
        own.setString("OwnerUUID", owner.toString());
        own.setString("Owner", "Alice");
        own.setInteger("Frequency", 42);
        TileNBTCompat.sanitizeCoFHSecurity(own, owner, true);
        assertEquals((byte) 2, own.getByte("Access"));
        assertEquals(owner.toString(), own.getString("OwnerUUID"));
        assertEquals("Alice", own.getString("Owner"));
        assertEquals(42, own.getInteger("Frequency"));

        NBTTagCompound foreign = (NBTTagCompound) own.copy();
        TileNBTCompat.sanitizeCoFHSecurity(foreign, other, true);
        assertEquals((byte) 0, foreign.getByte("Access"));
        assertFalse(foreign.hasKey("OwnerUUID"));
        assertFalse(foreign.hasKey("Owner"));
        assertEquals(-1, foreign.getInteger("Frequency"));

        NBTTagCompound lockedNoPlayer = new NBTTagCompound();
        lockedNoPlayer.setByte("Access", (byte) 1);
        lockedNoPlayer.setInteger("Frequency", 7);
        TileNBTCompat.sanitizeCoFHSecurity(lockedNoPlayer, null, true);
        assertEquals((byte) 0, lockedNoPlayer.getByte("Access"));
        assertEquals(-1, lockedNoPlayer.getInteger("Frequency"));

        TileEntity.addMapping(TileTesseract.class, "thermalexpansion.Tesseract");
        NBTTagCompound viaRegistry = (NBTTagCompound) own.copy();
        viaRegistry.setString("id", "thermalexpansion.Tesseract");
        TileNBTCompat.prepareCoFHCopy(viaRegistry, other);
        assertEquals((byte) 0, viaRegistry.getByte("Access"));
        assertFalse(viaRegistry.hasKey("OwnerUUID"));
        assertEquals(-1, viaRegistry.getInteger("Frequency"));

        NBTTagCompound legacyLocked = new NBTTagCompound();
        legacyLocked.setByte("Access", (byte) 2);
        legacyLocked.setString("Owner", "Alice");
        legacyLocked.setInteger("Frequency", 9);
        TileNBTCompat.sanitizeCoFHSecurity(legacyLocked, other, true);
        assertEquals((byte) 0, legacyLocked.getByte("Access"));
        assertFalse(legacyLocked.hasKey("Owner"));
        assertEquals(-1, legacyLocked.getInteger("Frequency"));
    }
}
