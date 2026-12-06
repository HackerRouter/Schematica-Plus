package com.github.lunatrius.schematica.compat;

import java.lang.reflect.Array;
import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import com.github.lunatrius.schematica.api.ISchematicVisualAdapter;
import com.github.lunatrius.schematica.util.SchematicTransform;

final class PneumaticCraftVisualAdapter implements ISchematicVisualAdapter {
    private static final String TILE_BASE = "pneumaticCraft.common.tileentity.TileEntityBase";
    private static final String PRESSURE_TUBE = "pneumaticCraft.common.tileentity.TileEntityPressureTube";

    @Override public String id() { return "pneumaticcraft:tile_packet"; }

    @Override public String protocol() { return VisualAdapters.environmentProtocol(); }

    @Override public boolean supports(TileEntity tile) {
        return Reflect.is(tile, TILE_BASE);
    }

    @Override public boolean replacesDescriptionPacket(TileEntity tile) { return false; }

    @Override public NBTTagCompound capture(TileEntity tile) throws Exception {
        NBTTagCompound packet = new NBTTagCompound();
        Reflect.call(tile, "writeToPacket", new Class<?>[] {NBTTagCompound.class}, packet);
        if (packet.hasNoTags()) return null;
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("Class", VisualAdapters.typeName(tile));
        tag.setTag("Packet", packet);
        return tag;
    }

    @Override public void restore(TileEntity tile, NBTTagCompound tag) throws Exception {
        if (!tag.getString("Class").equals(VisualAdapters.typeName(tile)) || !tag.hasKey("Packet", 10)) return;
        Reflect.call(tile, "readFromPacket", new Class<?>[] {NBTTagCompound.class}, tag.getCompoundTag("Packet").copy());
    }

    @Override public boolean transformsNBT(TileEntity tile) {
        return Reflect.is(tile, PRESSURE_TUBE);
    }

    @Override public void transformNBT(TileEntity tile, NBTTagCompound tag, char operation) {
        if (!Reflect.is(tile, PRESSURE_TUBE)) return;
        Map<String, NBTBase> moved = new LinkedHashMap<>();
        for (int side = 0; side < 6; side++) {
            String key = "sideConnected" + side;
            if (!tag.hasKey(key)) continue;
            int target = SchematicTransform.direction(operation, ForgeDirection.getOrientation(side)).ordinal();
            moved.put("sideConnected" + target, tag.getTag(key));
            tag.removeTag(key);
        }
        for (Map.Entry<String, NBTBase> entry : moved.entrySet()) tag.setTag(entry.getKey(), entry.getValue());
        if (tag.hasKey("modules", 9)) {
            NBTTagList list = tag.getTagList("modules", 10);
            for (int i = 0; i < list.tagCount(); i++) {
                NBTTagCompound entry = list.getCompoundTagAt(i);
                if (!entry.hasKey("side", 99)) continue;
                int side = entry.getInteger("side");
                if (side >= 0 && side < 6) {
                    entry.setInteger("side", SchematicTransform.direction(operation, ForgeDirection.getOrientation(side)).ordinal());
                }
            }
        }
    }

    @Override public void transformPreview(TileEntity tile, char operation) throws Exception {
        if (!Reflect.is(tile, PRESSURE_TUBE)) return;
        Object connected = Reflect.get(tile, "sidesConnected");
        if (connected != null && connected.getClass().isArray() && Array.getLength(connected) == 6) {
            SchematicTransform.sides(operation, connected);
        }
        Object modules = Reflect.get(tile, "modules");
        if (modules != null && modules.getClass().isArray() && Array.getLength(modules) == 6) {
            SchematicTransform.sides(operation, modules);
            for (int side = 0; side < 6; side++) {
                Object module = Array.get(modules, side);
                if (module == null) continue;
                ForgeDirection dir = ForgeDirection.getOrientation(side);
                try {
                    Reflect.call(module, "setDirection", new Class<?>[] {ForgeDirection.class}, dir);
                } catch (NoSuchMethodException ignored) {
                    try {
                        Reflect.field(module.getClass(), "dir").set(module, dir);
                    } catch (ReflectiveOperationException ignoredField) {}
                }
            }
        }
    }
}
