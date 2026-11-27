package com.github.lunatrius.schematica.compat;

import com.github.lunatrius.schematica.world.schematic.BlockMetaTransform;
import dan200.qcraft.shared.BlockQuantumComputer;
import dan200.qcraft.shared.TileEntityQBlock;
import dan200.qcraft.shared.TileEntityQuantumComputer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class QCraftCompatTest {
    @Test
    public void quantumBlockSidesAndDisplayedFaceRotate() {
        TileFacingAdapter adapter = new TileFacingAdapter();
        TileEntityQBlock tile = new TileEntityQBlock();

        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("s" + ForgeDirection.NORTH.ordinal(), 42);
        tag.setBoolean("c" + ForgeDirection.NORTH.ordinal(), true);
        tag.setInteger("d", ForgeDirection.NORTH.ordinal());
        tag.setInteger("c", ForgeDirection.NORTH.ordinal());

        adapter.transformNBT(tile, tag, 'Y');
        assertFalse(tag.hasKey("s" + ForgeDirection.NORTH.ordinal()));
        assertEquals(42, tag.getInteger("s" + ForgeDirection.EAST.ordinal()));
        assertTrue(tag.getBoolean("c" + ForgeDirection.EAST.ordinal()));
        assertEquals(ForgeDirection.EAST.ordinal(), tag.getInteger("d"));
        assertEquals(ForgeDirection.EAST.ordinal(), tag.getInteger("c"));
    }

    @Test
    public void entanglementFrequencyAndPortalIdSanitizedAndComputerRotates() {
        NBTTagCompound qblockTag = new NBTTagCompound();
        qblockTag.setInteger("f", 7);
        TileNBTCompat.sanitizeModCopy(TileEntityQBlock.class, qblockTag);
        assertEquals(-1, qblockTag.getInteger("f"));

        NBTTagCompound computerTag = new NBTTagCompound();
        computerTag.setInteger("f", 9);
        computerTag.setString("portalID", "alpha");
        TileNBTCompat.sanitizeModCopy(TileEntityQuantumComputer.class, computerTag);
        assertEquals(-1, computerTag.getInteger("f"));
        assertFalse(computerTag.hasKey("portalID"));

        BlockQuantumComputer computer = new BlockQuantumComputer();
        assertEquals(1, BlockMetaTransform.transform(computer, 0, 'Y'));
        assertEquals(2, BlockMetaTransform.transform(computer, 0, 'z'));
    }
}
