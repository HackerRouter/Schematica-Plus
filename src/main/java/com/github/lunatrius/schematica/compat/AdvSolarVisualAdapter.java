package com.github.lunatrius.schematica.compat;

import java.lang.reflect.Field;

import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagByte;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagInt;
import net.minecraft.nbt.NBTTagShort;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import com.github.lunatrius.schematica.api.ISchematicVisualAdapter;
import com.github.lunatrius.schematica.util.SchematicTransform;

final class AdvSolarVisualAdapter implements ISchematicVisualAdapter {
    private static final String BASE = "advsolar.common.tiles.TileEntityBase";
    private static final String MOLECULAR_TRANSFORMER = "advsolar.common.tiles.TileEntityMolecularTransformer";

    @Override public String id() { return "advsolar:tiles"; }

    @Override public boolean supports(TileEntity tile) { return Reflect.is(tile, BASE); }

    @Override public NBTTagCompound capture(TileEntity tile) throws Exception {
        NBTTagCompound tag = new NBTTagCompound();
        Short facing = readFacing(tile);
        if (facing != null) tag.setShort("facing", facing);
        Boolean active = readBoolean(tile, "getActive", "active");
        if (active != null) tag.setBoolean("active", active);
        if (Reflect.is(tile, MOLECULAR_TRANSFORMER)) {
            Boolean transformerActive = readBoolean(tile, "isActive", "isActive");
            if (transformerActive != null) tag.setBoolean("isActive", transformerActive);
        }
        return tag;
    }

    @Override public void restore(TileEntity tile, NBTTagCompound tag) throws Exception {
        if (tag.hasKey("facing", 99)) {
            short facing = tag.getShort("facing");
            writeShort(tile, "facing", facing);
            writeShort(tile, "prevFacing", facing);
        }
        if (tag.hasKey("active", 1)) {
            boolean active = tag.getBoolean("active");
            writeBoolean(tile, "active", active);
            writeBoolean(tile, "prevActive", active);
        }
        if (tag.hasKey("isActive", 1)) {
            boolean active = tag.getBoolean("isActive");
            writeBoolean(tile, "isActive", active);
            writeBoolean(tile, "prevActiveState", active);
        }
    }

    @Override public boolean transformsNBT(TileEntity tile) { return true; }

    @Override public void transformNBT(TileEntity tile, NBTTagCompound tag, char operation) {
        NBTBase raw = tag.getTag("facing");
        if (!(raw instanceof NBTBase.NBTPrimitive)) return;
        int facing = ((NBTBase.NBTPrimitive) raw).func_150287_d();
        if (facing < 0 || facing > 5) return;
        int turned = SchematicTransform.direction(operation, ForgeDirection.getOrientation(facing)).ordinal();
        tag.setTag("facing", raw instanceof NBTTagByte ? new NBTTagByte((byte) turned)
            : raw instanceof NBTTagShort ? new NBTTagShort((short) turned) : new NBTTagInt(turned));
    }

    @Override public void transformPreview(TileEntity tile, char operation) throws Exception {
        Short facing = readFacing(tile);
        if (facing == null || facing < 0 || facing > 5) return;
        short turned = (short) SchematicTransform.direction(operation, ForgeDirection.getOrientation(facing)).ordinal();
        writeShort(tile, "facing", turned);
        writeShort(tile, "prevFacing", turned);
    }

    private static Short readFacing(TileEntity tile) {
        try {
            Object value = Reflect.call(tile, "getFacing");
            if (value instanceof Number) return ((Number) value).shortValue();
        } catch (ReflectiveOperationException ignored) {}
        try {
            Object value = Reflect.get(tile, "facing");
            if (value instanceof Number) return ((Number) value).shortValue();
        } catch (ReflectiveOperationException ignored) {}
        return null;
    }

    private static Boolean readBoolean(TileEntity tile, String method, String field) {
        try {
            Object value = Reflect.call(tile, method);
            if (value instanceof Boolean) return (Boolean) value;
        } catch (ReflectiveOperationException ignored) {}
        try {
            Object value = Reflect.get(tile, field);
            if (value instanceof Boolean) return (Boolean) value;
        } catch (ReflectiveOperationException ignored) {}
        return null;
    }

    private static void writeShort(TileEntity tile, String name, short value) {
        for (Class<?> type = tile.getClass(); type != null && type != TileEntity.class; type = type.getSuperclass()) {
            try {
                Field field = type.getDeclaredField(name);
                if (field.getType() == short.class) {
                    field.setAccessible(true);
                    field.setShort(tile, value);
                }
            } catch (ReflectiveOperationException ignored) {}
        }
    }

    private static void writeBoolean(TileEntity tile, String name, boolean value) {
        for (Class<?> type = tile.getClass(); type != null && type != TileEntity.class; type = type.getSuperclass()) {
            try {
                Field field = type.getDeclaredField(name);
                if (field.getType() == boolean.class) {
                    field.setAccessible(true);
                    field.setBoolean(tile, value);
                }
            } catch (ReflectiveOperationException ignored) {}
        }
    }
}
