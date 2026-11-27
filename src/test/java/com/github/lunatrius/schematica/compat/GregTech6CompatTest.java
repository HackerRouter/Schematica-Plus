package com.github.lunatrius.schematica.compat;

import gregapi.cover.CoverData;
import gregapi.network.packets.data.PacketSyncDataByte;
import gregapi.tileentity.base.TileEntityBase10FacingDouble;
import gregapi.tileentity.connectors.TileEntityBase09Connector;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class GregTech6CompatTest {
    @Test
    public void packetCaptureAndRestoreProcessesAtTargetCoordinates() throws Exception {
        GregTech6VisualAdapter adapter = new GregTech6VisualAdapter();
        TileEntityBase10FacingDouble source = new TileEntityBase10FacingDouble();
        source.xCoord = 1;
        source.yCoord = 2;
        source.zCoord = 3;
        source.syncPayload = 42;

        assertTrue(adapter.supports(source));
        assertTrue(adapter.replacesDescriptionPacket(source));

        NBTTagCompound captured = adapter.capture(source);
        assertNotNull(captured);

        TileEntityBase10FacingDouble target = new TileEntityBase10FacingDouble();
        target.xCoord = 10;
        target.yCoord = 20;
        target.zCoord = 30;
        adapter.restore(target, captured);

        assertEquals(10, PacketSyncDataByte.lastX);
        assertEquals(20, PacketSyncDataByte.lastY);
        assertEquals(30, PacketSyncDataByte.lastZ);
        assertEquals((byte) 42, PacketSyncDataByte.lastData);
    }

    @Test
    public void facingConnectionsAndCoversTransformInNbt() {
        GregTech6VisualAdapter adapter = new GregTech6VisualAdapter();
        TileEntityBase10FacingDouble machine = new TileEntityBase10FacingDouble();
        assertTrue(adapter.transformsNBT(machine));

        NBTTagCompound tag = new NBTTagCompound();
        tag.setByte("gt.facing", (byte) ForgeDirection.NORTH.ordinal());
        tag.setByte("gt.facing.2nd", (byte) ForgeDirection.EAST.ordinal());
        tag.setByte("gt.connection", (byte) (ForgeDirection.NORTH.flag | ForgeDirection.UP.flag));

        NBTTagCompound covers = new NBTTagCompound();
        covers.setShort("c", (short) 101);
        covers.setShort("i", (short) 7);
        covers.setShort("2", (short) 3);
        covers.setShort("o", (short) 9);
        NBTTagCompound coverNbt = new NBTTagCompound();
        coverNbt.setInteger("k", 5);
        covers.setTag("u", coverNbt);
        covers.setBoolean("y", true);
        tag.setTag("gt.covers", covers);

        adapter.transformNBT(machine, tag, 'Y');

        assertEquals((byte) ForgeDirection.EAST.ordinal(), tag.getByte("gt.facing"));
        assertEquals((byte) ForgeDirection.SOUTH.ordinal(), tag.getByte("gt.facing.2nd"));
        assertEquals((byte) (ForgeDirection.EAST.flag | ForgeDirection.UP.flag), tag.getByte("gt.connection"));

        NBTTagCompound rotatedCovers = tag.getCompoundTag("gt.covers");
        assertFalse(rotatedCovers.hasKey("c"));
        assertEquals((short) 101, rotatedCovers.getShort("f"));
        assertEquals((short) 7, rotatedCovers.getShort("l"));
        assertEquals((short) 3, rotatedCovers.getShort("5"));
        assertEquals((short) 9, rotatedCovers.getShort("r"));
        assertEquals(5, rotatedCovers.getCompoundTag("x").getInteger("k"));
        assertTrue(rotatedCovers.getBoolean("y"));
    }

    @Test
    public void previewTransformRotatesFieldsAndCovers() throws Exception {
        GregTech6VisualAdapter adapter = new GregTech6VisualAdapter();
        TileEntityBase10FacingDouble machine = new TileEntityBase10FacingDouble();
        machine.mFacing = (byte) ForgeDirection.NORTH.ordinal();
        machine.mSecondFacing = (byte) ForgeDirection.WEST.ordinal();
        machine.mCovers = new CoverData();
        machine.mCovers.mIDs[ForgeDirection.NORTH.ordinal()] = 77;

        adapter.transformPreview(machine, 'Y');
        assertEquals((byte) ForgeDirection.EAST.ordinal(), machine.mFacing);
        assertEquals((byte) ForgeDirection.NORTH.ordinal(), machine.mSecondFacing);
        assertEquals((short) 0, machine.mCovers.mIDs[ForgeDirection.NORTH.ordinal()]);
        assertEquals((short) 77, machine.mCovers.mIDs[ForgeDirection.EAST.ordinal()]);

        TileEntityBase09Connector pipe = new TileEntityBase09Connector();
        pipe.mConnections = (byte) (ForgeDirection.NORTH.flag | ForgeDirection.EAST.flag);
        adapter.transformPreview(pipe, 'Y');
        assertEquals((byte) (ForgeDirection.EAST.flag | ForgeDirection.SOUTH.flag), pipe.mConnections);
    }
}
