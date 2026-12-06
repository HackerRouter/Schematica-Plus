package com.github.lunatrius.schematica.compat;

import java.util.Map;
import java.util.UUID;
import net.minecraft.block.Block;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import cpw.mods.fml.relauncher.ReflectionHelper;

public final class TileNBTCompat {
    private static Map<?, ?> idToClass;

    private TileNBTCompat() {}

    public static NBTTagCompound write(TileEntity tile) {
        NBTTagCompound tag = new NBTTagCompound();
        if (Reflect.is(tile, "mcp.mobius.betterbarrels.common.blocks.TileEntityBarrel")) {
            try {
                writeBarrel(tile, tag);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Could not capture barrel without registering a world position", e);
            }
        } else {
            tile.writeToNBT(tag);
        }
        if (tag.getString("id").isEmpty()) {
            Map<?, ?> names = ReflectionHelper.getPrivateValue(TileEntity.class, null, "classToNameMap", "field_145853_j");
            Object name = names.get(tile.getClass());
            if (!(name instanceof String)) throw new IllegalArgumentException("Unregistered tile " + tile.getClass().getName());
            tag.setString("id", (String) name);
        }
        tag.setInteger("x", tile.xCoord);
        tag.setInteger("y", tile.yCoord);
        tag.setInteger("z", tile.zCoord);
        return tag;
    }

    private static void writeBarrel(Object tile, NBTTagCompound tag) throws ReflectiveOperationException {
        tag.setInteger("version", ((Number) Reflect.get(tile, "version")).intValue());
        tag.setInteger("orientation", ((Enum<?>) Reflect.get(tile, "orientation")).ordinal());
        tag.setInteger("rotation", ((Enum<?>) Reflect.get(tile, "rotation")).ordinal());
        tag.setIntArray("sideUpgrades", ((int[]) Reflect.get(tile, "sideUpgrades")).clone());
        tag.setIntArray("sideMeta", ((int[]) Reflect.get(tile, "sideMetadata")).clone());
        tag.setBoolean("ticking", (Boolean) Reflect.get(tile, "isTicking"));
        tag.setBoolean("linked", (Boolean) Reflect.get(tile, "isLinked"));
        tag.setByte("nticks", ((Number) Reflect.get(tile, "nTicks")).byteValue());
        tag.setInteger("bspaceid", ((Number) Reflect.get(tile, "id")).intValue());
        Reflect.call(Reflect.get(tile, "coreUpgrades"), "writeToNBT", new Class<?>[] { NBTTagCompound.class }, tag);
        tag.setTag("storage", ((NBTTagCompound) Reflect.call(Reflect.call(tile, "getStorage"), "writeTagCompound")).copy());
    }

    public static void prepareCopy(NBTTagCompound tag, UUID player) {
        if (tag == null) return;
        prepareCoFHCopy(tag, player);
        Class<?> type = typeOf(tag.getString("id"));
        if (type == null) return;
        sanitizeSecurityCraftOwner(type, tag, player);
        sanitizeArtifactsPedestalOwner(type, tag, player);
        sanitizeModCopy(type, tag);
    }

    static void sanitizeSecurityCraftOwner(Class<?> type, NBTTagCompound tag, UUID player) {
        if (Reflect.type(type, "net.geforcemods.securitycraft.api.IOwnable") == null) return;
        String ownerUuid = tag.hasKey("ownerUUID", 8) ? tag.getString("ownerUUID") : "";
        String ownerName = tag.hasKey("owner", 8) ? tag.getString("owner") : "";
        boolean foreignUuid = !ownerUuid.isEmpty() && (player == null || !ownerUuid.equalsIgnoreCase(player.toString()));
        boolean legacyNameOnly = ownerUuid.isEmpty() && !ownerName.isEmpty() && !"owner".equals(ownerName);
        if (!foreignUuid && !legacyNameOnly) return;
        if (player != null) {
            tag.setString("ownerUUID", player.toString());
            tag.removeTag("owner");
        } else {
            tag.removeTag("ownerUUID");
            tag.removeTag("owner");
        }
    }

    static void sanitizeArtifactsPedestalOwner(Class<?> type, NBTTagCompound tag, UUID player) {
        if (Reflect.type(type, "com.draco18s.artifacts.entity.TileEntityDisplayPedestal") == null) return;
        long most = tag.hasKey("OwnerUUIDMost", 4) ? tag.getLong("OwnerUUIDMost") : 0L;
        long least = tag.hasKey("OwnerUUIDLeast", 4) ? tag.getLong("OwnerUUIDLeast") : 0L;
        String ownerName = tag.hasKey("OwnerName", 8) ? tag.getString("OwnerName") : "";
        boolean hasUuid = most != 0L || least != 0L;
        boolean foreignUuid = hasUuid && (player == null || player.getMostSignificantBits() != most || player.getLeastSignificantBits() != least);
        boolean legacyNameOnly = !hasUuid && !ownerName.isEmpty();
        if (!foreignUuid && !legacyNameOnly) return;
        tag.removeTag("OwnerName");
        if (player != null) {
            tag.setLong("OwnerUUIDMost", player.getMostSignificantBits());
            tag.setLong("OwnerUUIDLeast", player.getLeastSignificantBits());
        } else {
            tag.removeTag("OwnerUUIDMost");
            tag.removeTag("OwnerUUIDLeast");
        }
    }

    static void sanitizeModCopy(Class<?> type, NBTTagCompound tag) {
        if (Reflect.type(type, "dan200.computercraft.shared.computer.blocks.TileComputerBase") != null) {
            tag.removeTag("computerID");
            tag.removeTag("instanceID");
        }
        if (Reflect.type(type, "dan200.computercraft.shared.peripheral.diskdrive.TileDiskDrive") != null
            && tag.hasKey("item", 10)) {
            NBTTagCompound item = tag.getCompoundTag("item");
            if (item.hasKey("tag", 10)) item.getCompoundTag("tag").removeTag("diskID");
        }
        if (Reflect.type(type, "dan200.computercraft.shared.peripheral.modem.TileCable") != null) {
            tag.removeTag("peripheralID");
        }
        if (Reflect.type(type, "openperipheral.addons.glasses.TileEntityGlassesBridge") != null) {
            tag.removeTag("guid");
        }
        if (Reflect.type(type, "org.dave.CompactMachines.tileentity.TileEntityMachine") != null) {
            tag.setInteger("coords", -1);
            tag.setInteger("entangle-id", 0);
        }
        if (Reflect.type(type, "org.dave.CompactMachines.tileentity.TileEntityInterface") != null) {
            tag.setInteger("coords", -1);
        }
        if (Reflect.type(type, "sync.common.tileentity.TileEntityDualVertical") != null) {
            tag.setString("playerName", "");
            tag.setTag("playerNBT", new NBTTagCompound());
            tag.setBoolean("isHomeUnit", false);
            tag.setBoolean("vacating", false);
            if (tag.hasKey("occupied")) tag.setBoolean("occupied", false);
            if (tag.hasKey("syncing")) tag.setBoolean("syncing", false);
            if (tag.hasKey("constructionProgress")) tag.setFloat("constructionProgress", 0.0F);
        }
        if (Reflect.type(type, "com.rwtema.funkylocomotion.blocks.TileTeleport") != null) {
            tag.setInteger("ID", 0);
        }
        if (Reflect.type(type, "dan200.qcraft.shared.TileEntityQBlock") != null) {
            tag.setInteger("f", -1);
        }
        if (Reflect.type(type, "dan200.qcraft.shared.TileEntityQuantumComputer") != null) {
            tag.setInteger("f", -1);
            tag.removeTag("portalID");
        }
        if (Reflect.type(type, "thaumic.tinkerer.common.block.tile.TileGolemConnector") != null) {
            tag.removeTag("UUIDMost");
            tag.removeTag("UUIDLeast");
        }
        if (Reflect.type(type, "com.mrcrayfish.furniture.tileentity.TileEntityMailBox") != null) {
            tag.removeTag("OwnerUUID");
            tag.removeTag("OwnerName");
            if (tag.hasKey("Locked")) tag.setBoolean("Locked", false);
        }
        if (Reflect.type(type, "com.builtbroken.mc.prefab.tile.Tile") != null) {
            tag.removeTag("tileOwnerMostSigBit");
            tag.removeTag("tileOwnerLeastSigBit");
            tag.removeTag("tileOwnerUsername");
        }
    }

    public static boolean isTransientBlock(Block block) {
        return Reflect.is(block, "mrtjp.relocation.BlockMovingRow")
            || Reflect.is(block, "com.rwtema.funkylocomotion.blocks.BlockMoving");
    }

    public static void prepareEntityCopy(NBTTagCompound tag, double x, double y, double z) {
        if (tag == null) return;
        if (tag.hasKey("StartPosNew", 11) || tag.hasKey("MovingPathNew", 9)) {
            tag.setIntArray("StartPosNew", new int[] {(int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z)});
            tag.removeTag("MovingPathNew");
            if (tag.hasKey("MovingPos", 99)) tag.setInteger("MovingPos", 0);
        }
    }

    public static void prepareCoFHCopy(NBTTagCompound tag, UUID player) {
        Class<?> type = typeOf(tag.getString("id"));
        if (type == null || Reflect.type(type, "cofh.api.tileentity.ISecurable") == null) return;
        boolean tesseract = Reflect.type(type, "cofh.thermalexpansion.block.ender.TileTesseract") != null;
        sanitizeCoFHSecurity(tag, player, tesseract);
    }

    static void sanitizeCoFHSecurity(NBTTagCompound tag, UUID player, boolean tesseract) {
        String ownerUuid = tag.hasKey("OwnerUUID", 8) ? tag.getString("OwnerUUID") : "";
        String ownerName = tag.hasKey("Owner", 8) ? tag.getString("Owner") : "";
        boolean foreignOwner = !ownerUuid.isEmpty() && (player == null || !ownerUuid.equalsIgnoreCase(player.toString()));
        boolean locked = tag.hasKey("Access", 1) && tag.getByte("Access") != 0;
        boolean legacyNameOnly = ownerUuid.isEmpty() && !ownerName.isEmpty() && !"[None]".equals(ownerName) && (locked || tesseract);
        if (!foreignOwner && !legacyNameOnly && !(player == null && locked)) return;
        tag.setByte("Access", (byte) 0);
        tag.removeTag("OwnerUUID");
        tag.removeTag("Owner");
        if (tesseract && tag.hasKey("Frequency", 3)) tag.setInteger("Frequency", -1);
    }

    private static Class<?> typeOf(String id) {
        try {
            if (idToClass == null) idToClass = ReflectionHelper.getPrivateValue(TileEntity.class, null, "nameToClassMap", "field_145855_i");
            Object type = idToClass.get(id);
            return type instanceof Class ? (Class<?>) type : null;
        } catch (RuntimeException e) {
            return null;
        }
    }
}
