package com.github.lunatrius.schematica.compat;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;
import org.junit.Test;
import portalgun.common.tileentity.TileEntityAFP;
import portalgun.common.tileentity.TileEntityHEP;
import portalgun.common.tileentity.TileEntityPortalMod;

import static org.junit.Assert.assertEquals;

public class PortalGunCompatTest {
    @Test
    public void portalGunTilesRotateSideOn() {
        TileFacingAdapter adapter = new TileFacingAdapter();

        NBTTagCompound portalTag = new NBTTagCompound();
        portalTag.setInteger("sideOn", ForgeDirection.NORTH.ordinal());
        portalTag.setInteger("spSideOn", ForgeDirection.EAST.ordinal());
        adapter.transformNBT(new TileEntityPortalMod(), portalTag, 'Y');
        assertEquals(ForgeDirection.EAST.ordinal(), portalTag.getInteger("sideOn"));
        assertEquals(ForgeDirection.SOUTH.ordinal(), portalTag.getInteger("spSideOn"));

        NBTTagCompound afpTag = new NBTTagCompound();
        afpTag.setInteger("sideOn", ForgeDirection.NORTH.ordinal());
        adapter.transformNBT(new TileEntityAFP(), afpTag, 'Y');
        assertEquals(ForgeDirection.EAST.ordinal(), afpTag.getInteger("sideOn"));

        NBTTagCompound hepTag = new NBTTagCompound();
        hepTag.setInteger("sideOn", ForgeDirection.WEST.ordinal());
        adapter.transformNBT(new TileEntityHEP(), hepTag, 'Y');
        assertEquals(ForgeDirection.NORTH.ordinal(), hepTag.getInteger("sideOn"));
    }

    @Test
    public void portalGunCoordinateLinksRemapOnPaste() {
        NBTTagCompound afpTag = new NBTTagCompound();
        afpTag.setInteger("pairX", 10);
        afpTag.setInteger("pairY", 64);
        afpTag.setInteger("pairZ", 20);
        afpTag.setInteger(CoordinateLinks.MARKER, 0);
        CoordinateLinks.paste(CoordinateLinks.rulesFor(TileEntityAFP.class.getName()), afpTag, 5, 2, -3, 0);
        assertEquals(15, afpTag.getInteger("pairX"));
        assertEquals(66, afpTag.getInteger("pairY"));
        assertEquals(17, afpTag.getInteger("pairZ"));

        NBTTagCompound hepTag = new NBTTagCompound();
        hepTag.setInteger("hepOriginX", 1);
        hepTag.setInteger("hepOriginY", 2);
        hepTag.setInteger("hepOriginZ", 3);
        hepTag.setInteger(CoordinateLinks.MARKER, 0);
        CoordinateLinks.paste(CoordinateLinks.rulesFor(TileEntityHEP.class.getName()), hepTag, 10, 20, 30, 0);
        assertEquals(11, hepTag.getInteger("hepOriginX"));
        assertEquals(22, hepTag.getInteger("hepOriginY"));
        assertEquals(33, hepTag.getInteger("hepOriginZ"));
    }
}
