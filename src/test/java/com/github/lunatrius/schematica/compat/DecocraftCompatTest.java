package com.github.lunatrius.schematica.compat;

import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagIntArray;
import net.minecraft.nbt.NBTTagList;

import com.mia.props.common.TileFake;
import com.mia.props.common.TileProps;
import org.junit.Test;

import static org.junit.Assert.*;

public class DecocraftCompatTest {
    @Test public void rotatesAndMirrorsPropBlockRotation() {
        TileFacingAdapter adapter = new TileFacingAdapter();
        TileProps prop = new TileProps();
        assertTrue(adapter.supports(prop));

        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("BlockRotation", 2);
        adapter.transformNBT(prop, tag, 'Y');
        assertEquals(6, tag.getInteger("BlockRotation"));

        adapter.transformNBT(prop, tag, 'x');
        assertEquals(10, tag.getInteger("BlockRotation"));

        adapter.transformNBT(prop, tag, 'z');
        assertEquals(14, tag.getInteger("BlockRotation"));
    }

    @Test public void translatesPropSlavesAndFakeMasterLinks() {
        TileProps prop = new TileProps();
        assertTrue(CoordinateLinks.has(prop));
        NBTTagList slaves = new NBTTagList();
        slaves.appendTag(new NBTTagIntArray(new int[] {11, 64, 20}));
        slaves.appendTag(new NBTTagIntArray(new int[] {10, 65, 20}));
        NBTTagCompound propTag = new NBTTagCompound();
        propTag.setTag("slaves", slaves);

        CoordinateLinks.capture(prop, propTag, 10, 64, 20);
        NBTTagList capturedSlaves = propTag.getTagList("slaves", 11);
        assertArrayEquals(new int[] {1, 0, 0}, capturedSlaves.func_150306_c(0));
        assertArrayEquals(new int[] {0, 1, 0}, capturedSlaves.func_150306_c(1));

        List<CoordinateLinks.Spec> propRules = CoordinateLinks.rulesFor("com.mia.props.common.TileProps");
        propTag.setInteger("x", 0); propTag.setInteger("y", 0); propTag.setInteger("z", 0);
        CoordinateLinks.paste(propRules, propTag, 100, 70, 200, 0);
        NBTTagList pastedSlaves = propTag.getTagList("slaves", 11);
        assertArrayEquals(new int[] {101, 70, 200}, pastedSlaves.func_150306_c(0));
        assertArrayEquals(new int[] {100, 71, 200}, pastedSlaves.func_150306_c(1));

        TileFake fake = new TileFake();
        assertTrue(CoordinateLinks.has(fake));
        NBTTagCompound fakeTag = new NBTTagCompound();
        fakeTag.setIntArray("master", new int[] {10, 64, 20});
        CoordinateLinks.capture(fake, fakeTag, 10, 64, 20);
        assertArrayEquals(new int[] {0, 0, 0}, fakeTag.getIntArray("master"));

        List<CoordinateLinks.Spec> fakeRules = CoordinateLinks.rulesFor("com.mia.props.common.TileFake");
        fakeTag.setInteger("x", 1); fakeTag.setInteger("y", 0); fakeTag.setInteger("z", 0);
        CoordinateLinks.paste(fakeRules, fakeTag, 101, 70, 200, 0);
        assertArrayEquals(new int[] {100, 70, 200}, fakeTag.getIntArray("master"));
    }
}
