package com.github.lunatrius.schematica.compat;

import java.util.List;

import net.minecraft.nbt.NBTTagCompound;

import com.github.lunatrius.schematica.world.schematic.BlockMetaTransform;
import mcjty.lib.container.GenericBlock;
import mcjty.rftools.blocks.screens.ScreenControllerTileEntity;
import mcjty.rftools.blocks.shield.ShieldTEBase;
import mcjty.rftools.blocks.spaceprojector.BuilderTileEntity;
import mcjty.rftools.blocks.spaceprojector.SpaceChamberControllerTileEntity;
import mcjty.rftools.blocks.teleporter.MatterTransmitterTileEntity;
import org.junit.Test;

import static org.junit.Assert.*;

public class RFToolsCompatTest {
    @Test public void rotatesAndMirrorsMcJtyGenericBlockMeta() {
        GenericBlock horiz = new GenericBlock(true);
        assertEquals(3, BlockMetaTransform.transform(horiz, 0, 'Y'));
        assertEquals(2, BlockMetaTransform.transform(horiz, 3, 'x'));
        assertEquals(1, BlockMetaTransform.transform(horiz, 0, 'z'));
        assertEquals(8 | 3, BlockMetaTransform.transform(horiz, 8, 'Y'));

        GenericBlock sixWay = new GenericBlock(false);
        assertEquals(5, BlockMetaTransform.transform(sixWay, 2, 'Y'));
        assertEquals(0, BlockMetaTransform.transform(sixWay, 1, 'y'));
        assertEquals(8 | 4, BlockMetaTransform.transform(sixWay, 8 | 5, 'x'));
    }

    @Test public void translatesBuilderAndSpaceChamberBoundsAndScanPoint() {
        BuilderTileEntity builder = new BuilderTileEntity();
        assertTrue(CoordinateLinks.has(builder));
        NBTTagCompound bTag = new NBTTagCompound();
        bTag.setInteger("x", 10); bTag.setInteger("y", 64); bTag.setInteger("z", 20);
        bTag.setIntArray("minBox", new int[] {12, 65, 22});
        bTag.setIntArray("maxBox", new int[] {16, 68, 25});
        bTag.setIntArray("scan", new int[] {13, 66, 23});

        CoordinateLinks.capture(builder, bTag, 10, 64, 20);
        assertArrayEquals(new int[] {2, 1, 2}, bTag.getIntArray("minBox"));
        assertArrayEquals(new int[] {6, 4, 5}, bTag.getIntArray("maxBox"));
        assertArrayEquals(new int[] {3, 2, 3}, bTag.getIntArray("scan"));

        List<CoordinateLinks.Spec> bRules = CoordinateLinks.rulesFor("mcjty.rftools.blocks.spaceprojector.BuilderTileEntity");
        bTag.setInteger("x", 0); bTag.setInteger("y", 0); bTag.setInteger("z", 0);
        CoordinateLinks.paste(bRules, bTag, 100, 70, 200, 0);
        assertArrayEquals(new int[] {102, 71, 202}, bTag.getIntArray("minBox"));
        assertArrayEquals(new int[] {106, 74, 205}, bTag.getIntArray("maxBox"));
        assertArrayEquals(new int[] {103, 72, 203}, bTag.getIntArray("scan"));

        SpaceChamberControllerTileEntity chamber = new SpaceChamberControllerTileEntity();
        assertTrue(CoordinateLinks.has(chamber));
        NBTTagCompound cTag = new NBTTagCompound();
        cTag.setIntArray("minCorner", new int[] {20, 60, 30});
        cTag.setIntArray("maxCorner", new int[] {24, 64, 34});
        CoordinateLinks.capture(chamber, cTag, 20, 60, 30);
        assertArrayEquals(new int[] {0, 0, 0}, cTag.getIntArray("minCorner"));
        assertArrayEquals(new int[] {4, 4, 4}, cTag.getIntArray("maxCorner"));
    }

    @Test public void translatesSameDimTransmitterAndPreservesCrossDim() {
        MatterTransmitterTileEntity transmitter = new MatterTransmitterTileEntity();
        assertTrue(CoordinateLinks.has(transmitter));
        List<CoordinateLinks.Spec> rules = CoordinateLinks.rulesFor("mcjty.rftools.blocks.teleporter.MatterTransmitterTileEntity");

        NBTTagCompound local = new NBTTagCompound();
        local.setInteger(CoordinateLinks.MARKER, 0);
        local.setInteger("x", 1); local.setInteger("y", 2); local.setInteger("z", 3);
        local.setIntArray("dest", new int[] {5, 6, 7});
        local.setInteger("dim", 0);
        CoordinateLinks.paste(rules, local, 101, 72, 203, -1);
        assertArrayEquals(new int[] {105, 76, 207}, local.getIntArray("dest"));
        assertEquals(-1, local.getInteger("dim"));

        NBTTagCompound foreign = new NBTTagCompound();
        foreign.setInteger(CoordinateLinks.MARKER, 0);
        foreign.setInteger("x", 1); foreign.setInteger("y", 2); foreign.setInteger("z", 3);
        foreign.setIntArray("dest", new int[] {5, 6, 7});
        foreign.setInteger("dim", 7);
        CoordinateLinks.paste(rules, foreign, 101, 72, 203, -1);
        assertArrayEquals(new int[] {5, 6, 7}, foreign.getIntArray("dest"));
        assertEquals(7, foreign.getInteger("dim"));
    }

    @Test public void translatesScreenControllerConnectedScreenArrays() {
        ScreenControllerTileEntity controller = new ScreenControllerTileEntity();
        assertTrue(CoordinateLinks.has(controller));
        List<CoordinateLinks.Spec> rules = CoordinateLinks.rulesFor("mcjty.rftools.blocks.screens.ScreenControllerTileEntity");

        NBTTagCompound tag = new NBTTagCompound();
        tag.setIntArray("screensx", new int[] {12, 15});
        tag.setIntArray("screensy", new int[] {65, 66});
        tag.setIntArray("screensz", new int[] {23, 24});
        CoordinateLinks.capture(controller, tag, 10, 64, 20);
        assertArrayEquals(new int[] {2, 5}, tag.getIntArray("screensx"));
        assertArrayEquals(new int[] {1, 2}, tag.getIntArray("screensy"));
        assertArrayEquals(new int[] {3, 4}, tag.getIntArray("screensz"));

        tag.setInteger("x", 0); tag.setInteger("y", 0); tag.setInteger("z", 0);
        CoordinateLinks.paste(rules, tag, 50, 80, 90, 0);
        assertArrayEquals(new int[] {52, 55}, tag.getIntArray("screensx"));
        assertArrayEquals(new int[] {81, 82}, tag.getIntArray("screensy"));
        assertArrayEquals(new int[] {93, 94}, tag.getIntArray("screensz"));
    }

    @Test public void rotatesAndMirrorsShieldRelativeCoordinates() {
        TileFacingAdapter adapter = new TileFacingAdapter();
        ShieldTEBase shield = new ShieldTEBase();
        assertTrue(adapter.supports(shield));

        NBTTagCompound tag = new NBTTagCompound();
        tag.setByteArray("relcoords", new byte[] {0, 2, (byte) 0xff, (byte) 0xff, 0, 3});
        adapter.transformNBT(shield, tag, 'Y');
        byte[] turned = tag.getByteArray("relcoords");
        assertEquals(-3, (short) (((turned[0] & 0xff) << 8) | (turned[1] & 0xff)));
        assertEquals(-1, (short) (((turned[2] & 0xff) << 8) | (turned[3] & 0xff)));
        assertEquals(2, (short) (((turned[4] & 0xff) << 8) | (turned[5] & 0xff)));
    }
}
