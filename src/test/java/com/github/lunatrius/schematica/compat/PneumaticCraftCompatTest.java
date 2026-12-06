package com.github.lunatrius.schematica.compat;

import com.github.lunatrius.schematica.world.schematic.BlockMetaTransform;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.ForgeDirection;
import org.junit.Test;
import pneumaticCraft.common.block.BlockPneumaticCraft;
import pneumaticCraft.common.tileentity.TileEntityPressureChamberWall;
import pneumaticCraft.common.tileentity.TileEntityPressureTube;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class PneumaticCraftCompatTest {
    @Test
    public void packetAdapterCapturesRestoresAndRotatesTubeModules() throws Exception {
        PneumaticCraftVisualAdapter adapter = new PneumaticCraftVisualAdapter();
        TileEntityPressureTube source = new TileEntityPressureTube();
        source.packetValue = 99;

        assertTrue(adapter.supports(source));
        NBTTagCompound captured = adapter.capture(source);
        assertNotNull(captured);

        TileEntityPressureTube target = new TileEntityPressureTube();
        adapter.restore(target, captured);
        assertEquals(99, target.packetValue);

        NBTTagCompound tubeNbt = new NBTTagCompound();
        NBTTagList modules = new NBTTagList();
        NBTTagCompound module = new NBTTagCompound();
        module.setString("type", "safety_tube_module");
        module.setInteger("side", ForgeDirection.NORTH.ordinal());
        modules.appendTag(module);
        tubeNbt.setTag("modules", modules);

        adapter.transformNBT(source, tubeNbt, 'Y');
        assertEquals(ForgeDirection.EAST.ordinal(), tubeNbt.getTagList("modules", 10).getCompoundTagAt(0).getInteger("side"));

        source.sidesConnected[ForgeDirection.NORTH.ordinal()] = true;
        source.modules[ForgeDirection.NORTH.ordinal()] = "gauge";
        adapter.transformPreview(source, 'Y');
        assertFalse(source.sidesConnected[ForgeDirection.NORTH.ordinal()]);
        assertTrue(source.sidesConnected[ForgeDirection.EAST.ordinal()]);
        assertNull(source.modules[ForgeDirection.NORTH.ordinal()]);
        assertEquals("gauge", source.modules[ForgeDirection.EAST.ordinal()]);
    }

    public static final class DummyModule {
        public ForgeDirection dir = ForgeDirection.NORTH;
    }

    public static final class PersistentPressureTube extends TileEntityPressureTube {
        @Override
        public void writeToNBT(NBTTagCompound tag) {
            super.writeToNBT(tag);
            for (int i = 0; i < 6; i++) {
                if (sidesConnected[i]) tag.setBoolean("sideConnected" + i, true);
            }
        }

        @Override
        public void readFromNBT(NBTTagCompound tag) {
            super.readFromNBT(tag);
            for (int i = 0; i < 6; i++) {
                sidesConnected[i] = tag.getBoolean("sideConnected" + i);
            }
        }
    }

    @Test
    public void tubeConnectionsChamberWallLinksAndBlockRotation() {
        TileEntityPressureTube tube = new PersistentPressureTube();
        NBTTagCompound tag = new NBTTagCompound();
        tag.setBoolean("sideConnected" + ForgeDirection.NORTH.ordinal(), true);
        VisualAdapters.transformNBT(tube, () -> tag, 'Y');
        assertFalse(tag.hasKey("sideConnected" + ForgeDirection.NORTH.ordinal()));
        assertTrue(tag.getBoolean("sideConnected" + ForgeDirection.EAST.ordinal()));

        tube.sidesConnected[ForgeDirection.NORTH.ordinal()] = true;
        DummyModule module = new DummyModule();
        tube.modules[ForgeDirection.NORTH.ordinal()] = module;
        VisualAdapters.transformPreview(tube, 'Y');
        assertFalse(tube.sidesConnected[ForgeDirection.NORTH.ordinal()]);
        assertTrue(tube.sidesConnected[ForgeDirection.EAST.ordinal()]);
        assertEquals(ForgeDirection.EAST, module.dir);

        TileEntityPressureChamberWall wall = new TileEntityPressureChamberWall();
        NBTTagCompound wallTag = new NBTTagCompound();
        wallTag.setInteger("x", 10);
        wallTag.setInteger("y", 64);
        wallTag.setInteger("z", 20);
        wallTag.setInteger("valveX", 12);
        wallTag.setInteger("valveY", 65);
        wallTag.setInteger("valveZ", 20);
        CoordinateLinks.capture(wall, wallTag, 10, 64, 20);
        CoordinateLinks.transform(wall, wallTag, 'Y', 5, 5, 5);
        assertEquals(4, wallTag.getInteger("valveX"));
        assertEquals(1, wallTag.getInteger("valveY"));
        assertEquals(2, wallTag.getInteger("valveZ"));

        BlockPneumaticCraft horiz = new BlockPneumaticCraft(true, false);
        assertEquals(ForgeDirection.EAST.ordinal(), BlockMetaTransform.transform(horiz, ForgeDirection.NORTH.ordinal(), 'Y'));
        BlockPneumaticCraft full = new BlockPneumaticCraft(true, true);
        assertEquals(ForgeDirection.DOWN.ordinal(), BlockMetaTransform.transform(full, ForgeDirection.UP.ordinal(), 'y'));
        BlockPneumaticCraft fixed = new BlockPneumaticCraft(false, false);
        assertEquals(ForgeDirection.NORTH.ordinal(), BlockMetaTransform.transform(fixed, ForgeDirection.NORTH.ordinal(), 'Y'));
    }
}
