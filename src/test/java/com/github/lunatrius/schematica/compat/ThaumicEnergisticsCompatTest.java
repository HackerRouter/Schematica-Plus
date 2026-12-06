package com.github.lunatrius.schematica.compat;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;
import org.junit.Test;
import thaumicenergistics.common.items.ItemAEPart;
import thaumicenergistics.common.parts.PartEssentiaLevelEmitter;
import thaumicenergistics.common.parts.ThERotateablePart;
import thaumicenergistics.common.tiles.TileGearBox;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class ThaumicEnergisticsCompatTest {
    @Test
    public void partVisualFieldsCaptureAndRestore() throws Exception {
        ThERotateablePart source = new ThERotateablePart();
        source.isActive = true;
        source.isPowered = true;
        source.renderRotation = 2;

        NBTTagCompound captured = AE2VisualAdapter.captureObject(source);
        ThERotateablePart target = new ThERotateablePart();
        AE2VisualAdapter.restoreObject(target, captured);
        assertTrue(target.isActive);
        assertTrue(target.isPowered);
        assertEquals(2, target.renderRotation);

        PartEssentiaLevelEmitter emitter = new PartEssentiaLevelEmitter();
        emitter.isEmitting = true;
        NBTTagCompound emitterTag = AE2VisualAdapter.captureObject(emitter);
        PartEssentiaLevelEmitter emitterTarget = new PartEssentiaLevelEmitter();
        AE2VisualAdapter.restoreObject(emitterTarget, emitterTag);
        assertTrue(emitterTarget.isEmitting);
    }

    @Test
    public void partRotationTransformsAndMaterialTagStripped() {
        NBTTagCompound extra = new NBTTagCompound();
        extra.setByte("partRotation", (byte) 0);
        NBTTagCompound bus = new NBTTagCompound();
        bus.setTag("def:" + ForgeDirection.UP.ordinal(), new NBTTagCompound());
        bus.setTag("extra:" + ForgeDirection.UP.ordinal(), extra);

        AE2VisualAdapter.transformTag(bus, 'Y');
        NBTTagCompound rotatedExtra = bus.getCompoundTag("extra:" + ForgeDirection.UP.ordinal());
        assertEquals(1, rotatedExtra.getByte("partRotation"));
        AE2VisualAdapter.transformTag(bus, 'Y');
        assertEquals(3, bus.getCompoundTag("extra:" + ForgeDirection.UP.ordinal()).getByte("partRotation"));
        AE2VisualAdapter.transformTag(bus, 'Y');
        assertEquals(2, bus.getCompoundTag("extra:" + ForgeDirection.UP.ordinal()).getByte("partRotation"));
        AE2VisualAdapter.transformTag(bus, 'Y');
        assertEquals(0, bus.getCompoundTag("extra:" + ForgeDirection.UP.ordinal()).getByte("partRotation"));
        AE2VisualAdapter.transformTag(bus, 'z');
        assertEquals(3, bus.getCompoundTag("extra:" + ForgeDirection.UP.ordinal()).getByte("partRotation"));
        AE2VisualAdapter.transformTag(bus, 'z');
        assertEquals(0, bus.getCompoundTag("extra:" + ForgeDirection.UP.ordinal()).getByte("partRotation"));

        ItemStack partStack = new ItemStack(new ItemAEPart());
        NBTTagCompound itemTag = new NBTTagCompound();
        itemTag.setInteger("owner", 42);
        partStack.setTagCompound(itemTag);
        assertNull(AE2Items.materialTag(partStack));
    }

    @Test
    public void gearboxCrankablesMaskRotates() {
        TileFacingAdapter adapter = new TileFacingAdapter();
        TileGearBox tile = new TileGearBox();
        NBTTagCompound tag = new NBTTagCompound();
        tag.setByte("crankables", (byte) (1 << ForgeDirection.NORTH.ordinal()));

        adapter.transformNBT(tile, tag, 'Y');
        assertEquals((byte) (1 << ForgeDirection.EAST.ordinal()), tag.getByte("crankables"));
    }
}
