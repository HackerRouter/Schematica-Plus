package com.github.lunatrius.schematica.compat;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import com.github.lunatrius.schematica.api.ISchematicVisualAdapter;
import com.github.lunatrius.schematica.util.SchematicTransform;

final class BigReactorsVisualAdapter implements ISchematicVisualAdapter {
    private static final String RECTANGULAR_PART = "erogenousbeef.core.multiblock.rectangular.RectangularMultiblockTileEntityBase";
    private static final String PART_POSITION = "erogenousbeef.core.multiblock.rectangular.PartPosition";

    @Override public String id() { return "bigreactors:multiblock_part"; }

    @Override public boolean supports(TileEntity tile) { return Reflect.is(tile, RECTANGULAR_PART); }

    @Override public boolean replacesDescriptionPacket(TileEntity tile) { return false; }

    @Override public NBTTagCompound capture(TileEntity tile) throws Exception {
        Object outwards = Reflect.get(tile, "outwards");
        Object position = Reflect.get(tile, "position");
        if (outwards == null && position == null) return null;
        NBTTagCompound tag = new NBTTagCompound();
        if (outwards instanceof ForgeDirection) {
            tag.setByte("Outwards", (byte) ((ForgeDirection) outwards).ordinal());
        }
        if (position instanceof Enum) {
            tag.setString("Position", ((Enum<?>) position).name());
        }
        return tag;
    }

    @Override public void restore(TileEntity tile, NBTTagCompound tag) throws Exception {
        if (tag.hasKey("Outwards", 99)) {
            int ordinal = tag.getByte("Outwards");
            if (ordinal >= 0 && ordinal <= 6) {
                Reflect.field(tile.getClass(), "outwards").set(tile, ForgeDirection.getOrientation(ordinal));
            }
        }
        if (tag.hasKey("Position", 8)) {
            Class<?> posClass = Class.forName(PART_POSITION);
            Object value = Enum.valueOf(posClass.asSubclass(Enum.class), tag.getString("Position"));
            Reflect.field(tile.getClass(), "position").set(tile, value);
        }
    }

    @Override public void transformPreview(TileEntity tile, char operation) throws Exception {
        Object outwards = Reflect.get(tile, "outwards");
        if (outwards instanceof ForgeDirection && outwards != ForgeDirection.UNKNOWN) {
            Reflect.field(tile.getClass(), "outwards").set(tile, SchematicTransform.direction(operation, (ForgeDirection) outwards));
        }
        Object position = Reflect.get(tile, "position");
        if (position instanceof Enum) {
            ForgeDirection face = faceOf(((Enum<?>) position).name());
            if (face != null) {
                String turned = positionName(SchematicTransform.direction(operation, face));
                if (turned != null) {
                    Class<?> posClass = position.getClass();
                    Reflect.field(tile.getClass(), "position").set(tile, Enum.valueOf(posClass.asSubclass(Enum.class), turned));
                }
            }
        }
    }

    private static ForgeDirection faceOf(String positionName) {
        switch (positionName) {
            case "TopFace": return ForgeDirection.UP;
            case "BottomFace": return ForgeDirection.DOWN;
            case "NorthFace": return ForgeDirection.NORTH;
            case "SouthFace": return ForgeDirection.SOUTH;
            case "EastFace": return ForgeDirection.EAST;
            case "WestFace": return ForgeDirection.WEST;
            default: return null;
        }
    }

    private static String positionName(ForgeDirection side) {
        switch (side) {
            case UP: return "TopFace";
            case DOWN: return "BottomFace";
            case NORTH: return "NorthFace";
            case SOUTH: return "SouthFace";
            case EAST: return "EastFace";
            case WEST: return "WestFace";
            default: return null;
        }
    }
}
