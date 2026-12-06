package com.github.lunatrius.schematica.compat;

import java.util.UUID;

import org.dave.CompactMachines.tileentity.TileEntityInterface;
import org.dave.CompactMachines.tileentity.TileEntityMachine;
import org.junit.Test;

import com.draco18s.artifacts.entity.TileEntityDisplayPedestal;

import com.github.lunatrius.schematica.world.schematic.BlockMetaTransform;
import com.rwtema.funkylocomotion.blocks.BlockMoving;
import com.rwtema.funkylocomotion.blocks.BlockPusher;
import com.rwtema.funkylocomotion.blocks.TileSlider;
import com.rwtema.funkylocomotion.blocks.TileTeleport;
import mrtjp.mcframes.TileMotor;
import mrtjp.relocation.BlockMovingRow;
import net.minecraft.nbt.NBTTagCompound;
import sync.common.tileentity.TileEntityDualVertical;
import sync.common.tileentity.TileEntityTreadmill;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CopySafetyCompatTest {
    @Test public void compactMachinesSanitizesPocketCoordsAndRotatesInterface() {
        NBTTagCompound machineTag = new NBTTagCompound();
        machineTag.setInteger("coords", 5);
        machineTag.setInteger("entangle-id", 2);
        TileNBTCompat.sanitizeModCopy(TileEntityMachine.class, machineTag);
        assertEquals(-1, machineTag.getInteger("coords"));
        assertEquals(0, machineTag.getInteger("entangle-id"));

        NBTTagCompound ifaceTag = new NBTTagCompound();
        ifaceTag.setInteger("coords", 5);
        ifaceTag.setInteger("side", 2);
        TileNBTCompat.sanitizeModCopy(TileEntityInterface.class, ifaceTag);
        assertEquals(-1, ifaceTag.getInteger("coords"));

        TileFacingAdapter adapter = new TileFacingAdapter();
        adapter.transformNBT(new TileEntityInterface(), ifaceTag, 'Y');
        assertEquals(5, ifaceTag.getInteger("side"));
    }

    @Test public void syncSanitizesShellBindingAndRotatesDevices() {
        NBTTagCompound shellTag = new NBTTagCompound();
        shellTag.setInteger("face", 0);
        shellTag.setString("playerName", "Steve");
        NBTTagCompound playerNbt = new NBTTagCompound();
        playerNbt.setInteger("Score", 100);
        shellTag.setTag("playerNBT", playerNbt);
        shellTag.setBoolean("isHomeUnit", true);
        shellTag.setBoolean("vacating", true);
        shellTag.setBoolean("occupied", true);
        shellTag.setBoolean("syncing", true);
        shellTag.setFloat("constructionProgress", 0.75F);

        TileNBTCompat.sanitizeModCopy(TileEntityDualVertical.class, shellTag);
        assertEquals("", shellTag.getString("playerName"));
        assertTrue(shellTag.getCompoundTag("playerNBT").hasNoTags());
        assertFalse(shellTag.getBoolean("isHomeUnit"));
        assertFalse(shellTag.getBoolean("vacating"));
        assertFalse(shellTag.getBoolean("occupied"));
        assertFalse(shellTag.getBoolean("syncing"));
        assertEquals(0.0F, shellTag.getFloat("constructionProgress"), 1e-6F);

        TileFacingAdapter adapter = new TileFacingAdapter();
        adapter.transformNBT(new TileEntityDualVertical(), shellTag, 'Y');
        assertEquals(1, shellTag.getInteger("face"));

        NBTTagCompound treadmillTag = new NBTTagCompound();
        treadmillTag.setInteger("face", 1);
        adapter.transformNBT(new TileEntityTreadmill(), treadmillTag, 'x');
        assertEquals(3, treadmillTag.getInteger("face"));
    }

    @Test public void funkyLocomotionTransformsPusherSliderAndSanitizesTeleporter() {
        BlockPusher pusher = new BlockPusher();
        assertEquals(5, BlockMetaTransform.transform(pusher, 2, 'Y'));
        assertEquals(11, BlockMetaTransform.transform(pusher, 8, 'Y'));

        TileFacingAdapter adapter = new TileFacingAdapter();
        NBTTagCompound sliderTag = new NBTTagCompound();
        sliderTag.setByte("SlideDirection", (byte) 2);
        adapter.transformNBT(new TileSlider(), sliderTag, 'Y');
        assertEquals((byte) 5, sliderTag.getByte("SlideDirection"));

        NBTTagCompound teleTag = new NBTTagCompound();
        teleTag.setInteger("ID", 99);
        TileNBTCompat.sanitizeModCopy(TileTeleport.class, teleTag);
        assertEquals(0, teleTag.getInteger("ID"));

        assertTrue(TileNBTCompat.isTransientBlock(new BlockMoving()));
        assertFalse(TileNBTCompat.isTransientBlock(pusher));
    }

    @Test public void forgeRelocationTransformsMotorAndSkipsMovingRow() {
        TileFacingAdapter adapter = new TileFacingAdapter();
        TileMotor motor = new TileMotor();
        assertTrue(adapter.supports(motor));

        NBTTagCompound motorTag = new NBTTagCompound();
        motorTag.setByte("orient", (byte) (2 << 2 | 0));
        adapter.transformNBT(motor, motorTag, 'Y');
        int turned = motorTag.getByte("orient") & 255;
        assertEquals(5, turned >> 2);

        assertTrue(TileNBTCompat.isTransientBlock(new BlockMovingRow()));
    }

    @Test public void artifactsPedestalSanitizesForeignOwnerOnCopy() {
        UUID original = UUID.fromString("11111111-1111-1111-1111-111111111111");
        UUID paster = UUID.fromString("22222222-2222-2222-2222-222222222222");

        NBTTagCompound foreign = new NBTTagCompound();
        foreign.setString("OwnerName", "Alice");
        foreign.setLong("OwnerUUIDMost", original.getMostSignificantBits());
        foreign.setLong("OwnerUUIDLeast", original.getLeastSignificantBits());
        TileNBTCompat.sanitizeArtifactsPedestalOwner(TileEntityDisplayPedestal.class, foreign, paster);
        assertFalse(foreign.hasKey("OwnerName"));
        assertEquals(paster.getMostSignificantBits(), foreign.getLong("OwnerUUIDMost"));
        assertEquals(paster.getLeastSignificantBits(), foreign.getLong("OwnerUUIDLeast"));

        NBTTagCompound legacy = new NBTTagCompound();
        legacy.setString("OwnerName", "Alice");
        TileNBTCompat.sanitizeArtifactsPedestalOwner(TileEntityDisplayPedestal.class, legacy, null);
        assertFalse(legacy.hasKey("OwnerName"));
        assertFalse(legacy.hasKey("OwnerUUIDMost"));
        assertFalse(legacy.hasKey("OwnerUUIDLeast"));

        NBTTagCompound owned = new NBTTagCompound();
        owned.setString("OwnerName", "Bob");
        owned.setLong("OwnerUUIDMost", paster.getMostSignificantBits());
        owned.setLong("OwnerUUIDLeast", paster.getLeastSignificantBits());
        TileNBTCompat.sanitizeArtifactsPedestalOwner(TileEntityDisplayPedestal.class, owned, paster);
        assertEquals("Bob", owned.getString("OwnerName"));
    }
}
