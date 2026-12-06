package com.github.lunatrius.schematica.tool;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.block.BlockChest;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagDouble;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.World;

import com.github.lunatrius.schematica.api.ISchematic;
import com.github.lunatrius.schematica.api.SchematicRegion;
import com.github.lunatrius.schematica.compat.CoordinateLinks;
import com.github.lunatrius.schematica.compat.LiquidLogged;
import com.github.lunatrius.schematica.nbt.ForgeMultipart;
import com.github.lunatrius.schematica.nbt.NBTHelper;
import com.github.lunatrius.schematica.nbt.TileEntitySnapshots;
import com.github.lunatrius.schematica.reference.Reference;
import com.github.lunatrius.schematica.task.TaskRegistry;
import com.github.lunatrius.schematica.util.MessageException;
import com.github.lunatrius.schematica.util.MessageType;
import com.github.lunatrius.schematica.util.PlayerMessage;
import com.github.lunatrius.schematica.util.SchematicLimits;
import com.github.lunatrius.schematica.world.storage.RegionMask;
import com.github.lunatrius.schematica.world.storage.SchematicFluids;

import cpw.mods.fml.common.registry.GameData;

/** A snapshot of an edit. Only the server tick queue advances its mutable cursor. */
public final class WorldEditJob extends WorldEditTask {
    public enum Kind { PASTE, FILL, REPLACE, DELETE_PLACEMENT }
    public final int width, height, length, volume;
    public final Kind kind;
    public final boolean pasteWithoutUpdates;
    public final ReplaceBehavior replace;
    /** For DELETE_PLACEMENT: which non-air world blocks inside the placement are removed. */
    public PlacementDeletionMode deletion = PlacementDeletionMode.ENTIRE_VOLUME;
    private List<SchematicRegion> entityRemoval = new ArrayList<>();
    private boolean entitiesRemoved;
    private final Block replacement, target;
    private final int replacementMeta, targetMeta;
    private short[] blocks;
    /** Block metadata, 16 bits for EndlessIDs extended metadata (GTNH 2.9 frames store the material there). */
    private short[] metadata;
    /** commandNameSetblock */
    public static volatile String setblockCommand = "setblock";
    public static volatile String summonCommand = "summon";
    private final Map<Integer, NBTTagCompound> tiles = new HashMap<>();
    public boolean requireFinished;
    private final Map<Integer, String> fluids = new HashMap<>();
    private final List<Integer> pendingFluids = new ArrayList<>();
    private final List<NBTTagCompound> entities = new ArrayList<>();
    private final BitSet placed = new BitSet();
    private final BitSet failedBlocks = new BitSet();
    private int failedEntities;
    private RuntimeException firstFailure;
    public boolean completedTraversal;
    private BitSet selected;
    private final SilentBlockPlacement silentPlacement;
    private int cursor, phase, entityCursor;
    private boolean metadataPassComplete;
    private boolean worldValidated;

    public WorldEditJob(UUID player, int dimension, Kind kind, int x, int y, int z,
        int width, int height, int length, Block replacement, int replacementMeta, Block target, int targetMeta) {
        this(player, dimension, kind, x, y, z, width, height, length, replacement, replacementMeta, target, targetMeta, false, ReplaceBehavior.ALL);
    }

    public WorldEditJob(UUID player, int dimension, Kind kind, int x, int y, int z,
        int width, int height, int length, Block replacement, int replacementMeta, Block target, int targetMeta,
        boolean pasteWithoutUpdates, ReplaceBehavior replace) {
        super(player, dimension, x, y, z);
        SchematicLimits.coordinateBounds(x, y, z, (long) x + width - 1, (long) y + height - 1, (long) z + length - 1);
        this.kind = kind;
        this.width = width; this.height = height; this.length = length;
        this.volume = SchematicLimits.volume(width, height, length);
        this.replacement = replacement; this.replacementMeta = replacementMeta;
        this.target = target; this.targetMeta = targetMeta;
        this.pasteWithoutUpdates = kind == Kind.PASTE && pasteWithoutUpdates;
        this.replace = kind == Kind.PASTE ? replace : ReplaceBehavior.ALL;
        this.silentPlacement = this.pasteWithoutUpdates ? new SilentBlockPlacement() : null;
        this.metadataPassComplete = kind != Kind.PASTE || this.pasteWithoutUpdates;
    }

    public void capture(ISchematic source, boolean blockNBT, boolean includeEntities) {
        capture(source, blockNBT, includeEntities, null, false);
    }

    /**
     * bounds: the local [minX, minY, minZ, maxX, maxY, maxZ) part to paste (pasteLayerBehavior rendered_only), or null for all;
     * ignoreInventories: containers are pasted empty (pasteIgnoreInventories).
     */
    public void capture(ISchematic source, boolean blockNBT, boolean includeEntities, int[] bounds, boolean ignoreInventories) {
        List<SchematicRegion> regions = source.getRegions();
        if (bounds != null) {
            if (regions.isEmpty()) regions = Collections.singletonList(new SchematicRegion(
                "all", 0, 0, 0, width - 1, height - 1, length - 1));
            List<SchematicRegion> clipped = new ArrayList<>();
            for (SchematicRegion region : regions) {
                int ax = Math.max(region.minX, bounds[0]), ay = Math.max(region.minY, bounds[1]), az = Math.max(region.minZ, bounds[2]);
                int bx = Math.min(region.maxX, bounds[3] - 1), by = Math.min(region.maxY, bounds[4] - 1), bz = Math.min(region.maxZ, bounds[5] - 1);
                if (ax <= bx && ay <= by && az <= bz) clipped.add(new SchematicRegion(region.name, ax, ay, az, bx, by, bz));
            }
            if (clipped.isEmpty()) throw new MessageException("schematica.message.paste.outside_layers");
            regions = clipped;
        }
        setRegions(regions);
        this.blocks = new short[volume];
        this.metadata = new short[volume];
        for (int i = 0; i < volume; i++) {
            int sx = i % width, sz = i / width % length, sy = i / width / length;
            blocks[i] = (short) GameData.getBlockRegistry().getId(source.getBlock(sx, sy, sz));
            metadata[i] = (short) source.getBlockMetadata(sx, sy, sz);
        }
        for (Map.Entry<Long, String> entry : source.getStoredFluids().entrySet()) {
            long key = entry.getKey();
            int fx = SchematicFluids.x(key), fy = SchematicFluids.y(key), fz = SchematicFluids.z(key);
            if (fx >= width || fy >= height || fz >= length || !source.containsBlock(fx, fy, fz)) continue;
            if (bounds != null && !inside(bounds, fx, fy, fz)) continue;
            fluids.put(fx + width * (fz + length * fy), entry.getValue());
        }
        if (blockNBT) {
            for (TileEntity tile : source.getTileEntities()) {
                if (!source.containsBlock(tile.xCoord, tile.yCoord, tile.zCoord)) continue;
                if (tile.xCoord < 0 || tile.xCoord >= width || tile.yCoord < 0 || tile.yCoord >= height
                    || tile.zCoord < 0 || tile.zCoord >= length) continue;
                if (bounds != null && !inside(bounds, tile.xCoord, tile.yCoord, tile.zCoord)) continue;
                NBTTagCompound tag = NBTHelper.writeTileEntityToCompound(tile);
                if (ignoreInventories && tile instanceof IInventory) tag = emptied(tile, tag);
                TileEntitySnapshots.removeVisualData(tag);
                tiles.put(tile.xCoord + width * (tile.zCoord + length * tile.yCoord), tag);
            }
        }
        if (includeEntities) {
            for (Entity entity : source.getEntities()) {
                if (bounds != null && !inside(bounds, (int) Math.floor(entity.posX), (int) Math.floor(entity.posY), (int) Math.floor(entity.posZ))) continue;
                NBTTagCompound tag = NBTHelper.writeEntityToCompound(entity);
                if (tag != null) entities.add(tag);
            }
        }
    }

    private static boolean inside(int[] bounds, int x, int y, int z) {
        return x >= bounds[0] && y >= bounds[1] && z >= bounds[2] && x < bounds[3] && y < bounds[4] && z < bounds[5];
    }

    /** The tile entity's data with its slots cleared, read back through a copy so mod containers clear their own items. */
    private static NBTTagCompound emptied(TileEntity tile, NBTTagCompound tag) {
        try {
            TileEntity copy = NBTHelper.readTileEntityFromCompound((NBTTagCompound) tag.copy());
            if (copy instanceof IInventory) {
                IInventory inventory = (IInventory) copy;
                for (int i = 0; i < inventory.getSizeInventory(); i++) inventory.setInventorySlotContents(i, null);
                NBTTagCompound cleared = NBTHelper.writeTileEntityToCompound(copy);
                if (cleared != null) return cleared;
            }
        } catch (RuntimeException error) {
            Reference.logger.debug("Could not empty a pasted container", error);
        }
        tag.removeTag("Items");
        return tag;
    }

    /** pasteIgnoreBlockEntitiesEntirely: command pasting leaves block entity data out instead of refusing. */
    public void dropTiles() { tiles.clear(); }

    public boolean hasCommandNbt() { return !tiles.isEmpty() || !entities.isEmpty(); }

    /** Only the queued snapshot is changed; the loaded schematic keeps its complete data. */
    public void dropCommandNbt() { tiles.clear(); }

    public int commandCount() { return kind == Kind.PASTE ? volume + entities.size() : volume; }

    public void validateCommandFallback() {
        validateCommandFallback(false);
    }

    public void validateCommandFallback(boolean blocksOnly) {
        if (pasteWithoutUpdates) {
            throw new MessageException("schematica.message.edit.updates_require_singleplayer");
        }
        if (!blocksOnly && !tiles.isEmpty()) {
            throw new MessageException("schematica.message.edit.nbt_requires_singleplayer");
        }
        for (Map.Entry<Integer, String> entry : fluids.entrySet()) {
            if (selected == null || selected.get(entry.getKey())) fluidCommand(entry.getKey(), entry.getValue());
        }
        Set<Block> checked = new HashSet<>();
        if (kind == Kind.DELETE_PLACEMENT) checked.add(replacement);
        for (int i = 0; i < (kind == Kind.PASTE ? volume : 1); i++) {
            Block block = kind == Kind.PASTE ? GameData.getBlockRegistry().getObjectById(blocks[i] & 0xffff) : replacement;
            if (block != null && checked.add(block)) {
                String name = GameData.getBlockRegistry().getNameForObject(block);
                int checkY = Math.abs((long) y) > Math.abs((long) y + height - 1) ? y : y + height - 1;
                if (name == null || blockCommand(-30000000, checkY, -30000000, name, 15).length() > 100) {
                    throw new MessageException("schematica.message.edit.command_too_long");
                }
            }
        }
    }

    private String fluidCommand(int index, String fluid) {
        int wx = x + index % width, wz = z + index / width % length, wy = y + index / width / length;
        if (fluid != null && (!fluid.matches("[a-zA-Z0-9_.:-]+") || !LiquidLogged.storable(wx, wy, wz))) {
            throw new MessageException("schematica.message.edit.fluid_failed", wx, wy, wz, fluid);
        }
        String command = "/liquidlogged " + (fluid == null ? "clear" : "set") + " " + wx + " " + wy + " " + wz
            + (fluid == null ? "" : " " + fluid);
        if (command.length() > 100) throw new MessageException("schematica.message.edit.command_too_long");
        return command;
    }

    public String followupFluidCommand(int index, World world, boolean replacing) {
        if (world == null || kind != Kind.PASTE || index >= volume || selected != null && !selected.get(index)) return null;
        String desired = fluids.get(index);
        if (desired == null && !LiquidLogged.present()) return null;
        int wx = x + index % width, wz = z + index / width % length, wy = y + index / width / length;
        Block block = GameData.getBlockRegistry().getObjectById(blocks[index] & 0xffff);
        if (block == null || !pastes(block, world.isAirBlock(wx, wy, wz))) return null;
        String current = LiquidLogged.fluid(world, wx, wy, wz);
        if (Objects.equals(current, desired) && (!replacing || desired == null)) return null;
        return fluidCommand(index, desired);
    }

    public String command(int index, World world) {
        if (index >= volume) return entityCommand(index - volume);
        if (selected != null && !selected.get(index)) return null;
        int wx = x + index % width, wz = z + index / width % length, wy = y + index / width / length;
        if (kind == Kind.REPLACE && (world.getBlock(wx, wy, wz) != target
            || world.getBlockMetadata(wx, wy, wz) != targetMeta)) return null;
        if (kind == Kind.DELETE_PLACEMENT && !deletes(index, world, wx, wy, wz)) return null;
        Block block = kind == Kind.PASTE ? GameData.getBlockRegistry().getObjectById(blocks[index] & 0xffff) : replacement;
        if (block == null || kind == Kind.PASTE && com.github.lunatrius.schematica.compat.TileNBTCompat.isTransientBlock(block)
            || !pastes(block, world.isAirBlock(wx, wy, wz))) return null;
        int meta = kind == Kind.PASTE ? metadata[index] & 0xffff : replacementMeta;
        if (world.blockExists(wx, wy, wz) && world.getBlock(wx, wy, wz) == block
            && world.getBlockMetadata(wx, wy, wz) == meta) return null;
        return blockCommand(wx, wy, wz, GameData.getBlockRegistry().getNameForObject(block), meta);
    }

    /** Encodes the whole edit for the remote edit protocol; blocks are stored by registry name. */
    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("version", 1);
        tag.setString("kind", kind.name());
        tag.setIntArray("bounds", new int[] {x, y, z, width, height, length});
        tag.setBoolean("updates", pasteWithoutUpdates);
        tag.setString("replace", replace.value);
        tag.setString("deletion", deletion.value);
        if (replacement != null) { tag.setString("replacement", name(replacement)); tag.setInteger("replacementMeta", replacementMeta); }
        if (target != null) { tag.setString("target", name(target)); tag.setInteger("targetMeta", targetMeta); }
        if (selected != null) tag.setByteArray("mask", selected.toByteArray());
        if (blocks != null) {
            List<String> palette = new ArrayList<>();
            Map<Short, Integer> indices = new HashMap<>();
            byte[] cells = new byte[volume * 2];
            for (int i = 0; i < volume; i++) {
                Integer index = indices.get(blocks[i]);
                if (index == null) {
                    Block block = GameData.getBlockRegistry().getObjectById(blocks[i] & 0xffff);
                    index = palette.size();
                    palette.add(block == null ? "minecraft:air" : name(block));
                    indices.put(blocks[i], index);
                }
                cells[i * 2] = (byte) (index >> 8);
                cells[i * 2 + 1] = (byte) (int) index;
            }
            NBTTagList names = new NBTTagList();
            for (String entry : palette) names.appendTag(new NBTTagString(entry));
            tag.setTag("palette", names);
            tag.setByteArray("cells", cells);
            byte[] low = new byte[volume], high = new byte[volume];
            boolean extended = false;
            for (int i = 0; i < volume; i++) {
                low[i] = (byte) metadata[i];
                high[i] = (byte) (metadata[i] >> 8);
                extended |= high[i] != 0;
            }
            tag.setByteArray("meta", low);
            if (extended) tag.setByteArray("metaHigh", high);
        }
        NBTTagList tileList = new NBTTagList();
        for (Map.Entry<Integer, NBTTagCompound> entry : tiles.entrySet()) {
            NBTTagCompound tile = new NBTTagCompound();
            tile.setInteger("index", entry.getKey());
            tile.setTag("data", entry.getValue());
            tileList.appendTag(tile);
        }
        tag.setTag("tiles", tileList);
        if (!fluids.isEmpty()) {
            NBTTagList fluidList = new NBTTagList();
            for (Map.Entry<Integer, String> entry : fluids.entrySet()) {
                NBTTagCompound fluid = new NBTTagCompound();
                fluid.setInteger("index", entry.getKey());
                fluid.setString("FluidName", entry.getValue());
                fluidList.appendTag(fluid);
            }
            tag.setTag("fluids", fluidList);
        }
        NBTTagList entityList = new NBTTagList();
        for (NBTTagCompound entity : entities) entityList.appendTag(entity);
        tag.setTag("entities", entityList);
        NBTTagList removal = new NBTTagList();
        for (SchematicRegion box : entityRemoval) {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setIntArray("box", new int[] {box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ});
            removal.appendTag(entry);
        }
        tag.setTag("removeEntities", removal);
        return tag;
    }

    private static String name(Block block) {
        String name = GameData.getBlockRegistry().getNameForObject(block);
        if (name == null) throw new IllegalArgumentException("Unregistered block");
        return name;
    }

    private static Block block(String name) {
        if (!GameData.getBlockRegistry().containsKey(name)) throw new IllegalArgumentException("Unknown block " + name);
        return GameData.getBlockRegistry().getObject(name);
    }

    /** Decodes a remote edit, checking every size and reference against this server. */
    public static WorldEditJob read(NBTTagCompound tag, UUID player, int dimension) {
        if (tag.getInteger("version") != 1) throw new IllegalArgumentException("Unsupported edit version");
        Kind kind = Kind.valueOf(tag.getString("kind"));
        int[] bounds = tag.getIntArray("bounds");
        if (bounds.length != 6) throw new IllegalArgumentException("Invalid edit bounds");
        Block replacement = tag.hasKey("replacement", 8) ? block(tag.getString("replacement")) : null;
        Block target = tag.hasKey("target", 8) ? block(tag.getString("target")) : null;
        if ((kind == Kind.FILL || kind == Kind.REPLACE || kind == Kind.DELETE_PLACEMENT) && replacement == null) throw new IllegalArgumentException("Missing fill block");
        if (kind == Kind.REPLACE && target == null) throw new IllegalArgumentException("Missing target block");
        if (kind == Kind.DELETE_PLACEMENT && replacement != Blocks.air) throw new IllegalArgumentException("Deletion must place air");
        WorldEditJob job = new WorldEditJob(player, dimension, kind, bounds[0], bounds[1], bounds[2], bounds[3], bounds[4], bounds[5],
            replacement, tag.getInteger("replacementMeta") & 0xffff, target, tag.getInteger("targetMeta") & 0xffff,
            tag.getBoolean("updates"), ReplaceBehavior.parse(tag.getString("replace")));
        job.deletion = PlacementDeletionMode.parse(tag.getString("deletion"));
        if (tag.hasKey("mask", 7)) {
            BitSet mask = BitSet.valueOf(tag.getByteArray("mask"));
            if (mask.length() > job.volume) throw new IllegalArgumentException("Invalid region mask");
            job.selected = mask;
        }
        if (kind == Kind.PASTE || kind == Kind.DELETE_PLACEMENT) {
            NBTTagList names = tag.getTagList("palette", 8);
            byte[] cells = tag.getByteArray("cells"), meta = tag.getByteArray("meta"), metaHigh = tag.getByteArray("metaHigh");
            if (names.tagCount() == 0 || names.tagCount() > 65536 || cells.length != job.volume * 2 || meta.length != job.volume
                || metaHigh.length != 0 && metaHigh.length != job.volume) {
                throw new IllegalArgumentException("Invalid edit blocks");
            }
            short[] ids = new short[names.tagCount()];
            for (int i = 0; i < ids.length; i++) ids[i] = (short) GameData.getBlockRegistry().getId(block(names.getStringTagAt(i)));
            job.blocks = new short[job.volume];
            for (int i = 0; i < job.volume; i++) {
                int index = (cells[i * 2] & 0xff) << 8 | cells[i * 2 + 1] & 0xff;
                if (index >= ids.length) throw new IllegalArgumentException("Invalid palette index");
                job.blocks[i] = ids[index];
            }
            job.metadata = new short[job.volume];
            for (int i = 0; i < job.volume; i++) job.metadata[i] = (short) ((meta[i] & 0xff) | (metaHigh.length == 0 ? 0 : (metaHigh[i] & 0xff) << 8));
        }
        NBTTagList tileList = tag.getTagList("tiles", 10);
        if (kind != Kind.PASTE && tileList.tagCount() > 0) throw new IllegalArgumentException("Tile data outside a paste");
        for (int i = 0; i < tileList.tagCount(); i++) {
            NBTTagCompound tile = tileList.getCompoundTagAt(i);
            int index = tile.getInteger("index");
            if (index < 0 || index >= job.volume || !tile.hasKey("data", 10)) throw new IllegalArgumentException("Invalid tile entry");
            job.tiles.put(index, tile.getCompoundTag("data"));
        }
        NBTTagList fluidList = tag.getTagList("fluids", 10);
        if (kind != Kind.PASTE && fluidList.tagCount() > 0) throw new IllegalArgumentException("Fluid data outside a paste");
        for (int i = 0; i < fluidList.tagCount(); i++) {
            NBTTagCompound fluid = fluidList.getCompoundTagAt(i);
            int index = fluid.getInteger("index");
            String name = fluid.getString("FluidName");
            if (index < 0 || index >= job.volume || name.isEmpty()) throw new IllegalArgumentException("Invalid fluid entry");
            job.fluids.put(index, name);
        }
        NBTTagList entityList = tag.getTagList("entities", 10);
        if (kind != Kind.PASTE && entityList.tagCount() > 0) throw new IllegalArgumentException("Entities outside a paste");
        for (int i = 0; i < entityList.tagCount(); i++) job.entities.add(entityList.getCompoundTagAt(i));
        NBTTagList removal = tag.getTagList("removeEntities", 10);
        if (removal.tagCount() > 256) throw new IllegalArgumentException("Too many entity boxes");
        for (int i = 0; i < removal.tagCount(); i++) {
            int[] box = removal.getCompoundTagAt(i).getIntArray("box");
            if (box.length != 6 || box[0] < job.x || box[1] < job.y || box[2] < job.z
                || box[3] >= job.x + job.width || box[4] >= job.y + job.height || box[5] >= job.z + job.length
                || box[0] > box[3] || box[1] > box[4] || box[2] > box[5]) throw new IllegalArgumentException("Invalid entity box");
            job.entityRemoval.add(new SchematicRegion(Integer.toString(i), box[0], box[1], box[2], box[3], box[4], box[5]));
        }
        return job;
    }

    /** TaskDeleteBlocksByPlacement: only non-air world blocks the deletion mode selects. */
    private boolean deletes(int index, World world, int wx, int wy, int wz) {
        Block existing = world.getBlock(wx, wy, wz);
        if (existing.isAir(world, wx, wy, wz)) return false;
        Block schematic = GameData.getBlockRegistry().getObjectById(blocks[index] & 0xffff);
        boolean schematicAir = schematic == null || schematic == Blocks.air;
        return deletion.deletes(schematicAir, existing == schematic && world.getBlockMetadata(wx, wy, wz) == (metadata[index] & 0xffff));
    }

    /** TaskFillArea.directRemoveEntities: non-player entities inside these world boxes are removed before deleting. */
    public void removeEntitiesIn(List<SchematicRegion> boxes) { entityRemoval = new ArrayList<>(boxes); }

    public boolean removesEntities() { return !entityRemoval.isEmpty(); }

    private void removeEntities(WorldServer world) {
        for (SchematicRegion box : entityRemoval) {
            AxisAlignedBB bounds = AxisAlignedBB.getBoundingBox(box.minX, box.minY, box.minZ,
                box.maxX + 1, box.maxY + 1, box.maxZ + 1);
            for (Object found : world.getEntitiesWithinAABBExcludingEntity(null, bounds)) {
                Entity entity = (Entity) found;
                if (!(entity instanceof EntityPlayer) && !entity.isDead) {
                    entity.setDead();
                    entityCount++;
                }
            }
        }
    }

    public interface CellFilter { boolean keep(int x, int y, int z); }

    /** Drops world positions the filter rejects, such as those outside the render layer range. */
    public void restrict(CellFilter filter) {
        BitSet next = selected == null ? new BitSet(volume) : (BitSet) selected.clone();
        if (selected == null) next.set(0, volume);
        for (int index = next.nextSetBit(0); index >= 0; index = next.nextSetBit(index + 1)) {
            if (!filter.keep(x + index % width, y + index / width / length, z + index / width % length)) next.clear(index);
        }
        selected = next;
    }

    /** Paste skips per the replace behavior, and never writes air over air; fills and deletes always apply. */
    private boolean pastes(Block block, boolean worldAir) {
        if (kind != Kind.PASTE) return true;
        boolean air = block == Blocks.air;
        return !(air && worldAir) && replace.places(worldAir, air);
    }

    String blockCommand(int x, int y, int z, String block, int metadata) {
        return "/" + setblockCommand + " " + x + " " + y + " " + z + " " + block + " " + metadata + (replace == ReplaceBehavior.NONE ? " keep" : " replace");
    }

    public void setRegions(List<SchematicRegion> regions) {
        selected = regions.isEmpty() ? null : RegionMask.create(regions, width, height, length);
    }

    public void flushBlockChanges(WorldServer world) {
        if (silentPlacement != null) silentPlacement.flush(world, (wx, wy, wz, error) ->
            recordBlockFailure(wx - x + width * (wz - z + length * (wy - y)), error));
        storeFluids(world);
    }

    public int storedFluidCount() { return fluids.size(); }

    private void storeFluids(WorldServer world) {
        for (int index : pendingFluids) {
            if (failedBlocks.get(index)) continue;
            int wx = x + index % width, wz = z + index / width % length, wy = y + index / width / length;
            String fluid = fluids.get(index);
            if (LiquidLogged.store(world, wx, wy, wz, fluid) || fluid == null) continue;
            String present = LiquidLogged.fluid(world, wx, wy, wz);
            if (!fluid.equals(present)) recordBlockFailure(index, new MessageException("schematica.message.edit.fluid_failed", wx, wy, wz, fluid));
        }
        pendingFluids.clear();
    }

    public int failedBlockCount() { return failedBlocks.cardinality(); }
    public int failedEntityCount() { return failedEntities; }
    @Override public RuntimeException failure() { return firstFailure; }

    @Override public Outcome outcome() {
        if (cancelled || !completedTraversal) return Outcome.FAILED;
        return firstFailure == null ? Outcome.FINISHED : Outcome.PARTIAL;
    }

    public void recordEntityFailure(Throwable error) {
        failedEntities++;
        rememberFailure(error);
    }

    public String entityId(int index) { return entities.get(index).getString("id"); }

    String entityCommand(int index) {
        NBTTagCompound tag = entities.get(index);
        String id = tag.getString("id");
        if (id.isEmpty() || !id.matches("[A-Za-z0-9_.:-]+")) throw new MessageException("schematica.message.edit.entity_failed", id);
        NBTTagList pos = tag.getTagList("Pos", 6);
        String command = "/" + summonCommand + " " + id + " " + coordinate(pos.func_150309_d(0) + x) + " "
            + coordinate(pos.func_150309_d(1) + y) + " " + coordinate(pos.func_150309_d(2) + z);
        List<String> data = new ArrayList<>();
        if (tag.hasKey("TileX")) {
            data.add("TileX:" + (tag.getInteger("TileX") + x));
            data.add("TileY:" + (tag.getInteger("TileY") + y));
            data.add("TileZ:" + (tag.getInteger("TileZ") + z));
            data.add("Direction:" + tag.getByte("Direction") + "b");
        }
        if (tag.hasKey("Motive", 8) && plain(tag.getString("Motive"))) data.add("Motive:\"" + tag.getString("Motive") + "\"");
        String result = withData(command, data);
        if (result.length() > 100) throw new MessageException("schematica.message.edit.command_too_long");
        List<String> optional = new ArrayList<>();
        NBTTagList rotation = tag.getTagList("Rotation", 5);
        if (rotation.tagCount() == 2) {
            optional.add("Rotation:[" + coordinate(rotation.func_150308_e(0)) + "f," + coordinate(rotation.func_150308_e(1)) + "f]");
        }
        if (tag.hasKey("ItemRotation")) optional.add("ItemRotation:" + tag.getByte("ItemRotation") + "b");
        if (tag.hasKey("Item", 10)) {
            NBTTagCompound item = tag.getCompoundTag("Item");
            optional.add("Item:{id:" + item.getShort("id") + "s,Count:" + item.getByte("Count") + "b,Damage:" + item.getShort("Damage") + "s}");
        }
        if (tag.hasKey("CustomName", 8) && plain(tag.getString("CustomName"))) optional.add("CustomName:\"" + tag.getString("CustomName") + "\"");
        for (String entry : optional) {
            data.add(entry);
            String candidate = withData(command, data);
            if (candidate.length() <= 100) result = candidate;
            else data.remove(data.size() - 1);
        }
        return result;
    }

    private static String withData(String command, List<String> data) {
        return data.isEmpty() ? command : command + " {" + String.join(",", data) + "}";
    }

    private static boolean plain(String text) {
        return !text.isEmpty() && text.indexOf('"') < 0 && text.indexOf('\\') < 0;
    }

    private static String coordinate(double value) {
        String text = String.format(Locale.ROOT, "%.3f", value);
        text = text.replaceAll("0+$", "");
        return text.endsWith(".") ? text.substring(0, text.length() - 1) : text;
    }

    public void recordBlockFailure(int index, Throwable error) {
        if (!placed.get(index)) failedBlocks.set(index);
        if (firstFailure != null) return;
        if (!(error instanceof MessageException)) {
            MessageException detail = new MessageException("schematica.message.edit.cell_failed",
                x + index % width, y + index / width / length, z + index / width % length, error.getClass().getSimpleName());
            detail.initCause(error);
            error = detail;
        }
        rememberFailure(error);
    }

    private void rememberFailure(Throwable error) {
        if (firstFailure == null) firstFailure = error instanceof RuntimeException
            ? (RuntimeException) error : new IllegalStateException("Paste callback failed", error);
    }

    @Override
    public PlayerMessage finishedMessage(boolean success) {
        if (kind == Kind.PASTE && firstFailure != null) {
            Object detail = firstFailure instanceof MessageException
                ? new PlayerMessage(MessageType.ERROR, ((MessageException) firstFailure).key(), ((MessageException) firstFailure).arguments())
                : firstFailure.getClass().getSimpleName();
            return new PlayerMessage(MessageType.ERROR, "schematica.message.edit.paste_errors",
                blockCount, entityCount, failedBlockCount(), failedEntities, detail);
        }
        if (success && blockCount == 0 && entityCount == 0) {
            return new PlayerMessage(MessageType.INFO, "schematica.message.edit.no_changes");
        }
        if (kind != Kind.DELETE_PLACEMENT) return super.finishedMessage(success);
        return success ? new PlayerMessage(MessageType.SUCCESS, "schematica.message.edit.placement_deleted", blockCount)
            : new PlayerMessage(MessageType.ERROR, "schematica.message.edit.placement_delete_failed");
    }

    public TaskRegistry.Kind taskKind() {
        if (kind == Kind.PASTE) return TaskRegistry.Kind.PASTE;
        if (kind == Kind.REPLACE) return TaskRegistry.Kind.REPLACE;
        return replacement != null && replacement == Blocks.air ? TaskRegistry.Kind.DELETE : TaskRegistry.Kind.FILL;
    }

    public void publishProgress(TaskRegistry.Task task) {
        TaskRegistry.Stage stage = phase == 0 ? TaskRegistry.Stage.STRUCTURE : phase == 1
            ? TaskRegistry.Stage.DECORATIONS : phase == 2 ? TaskRegistry.Stage.UPDATES : TaskRegistry.Stage.ENTITIES;
        long completed = phase < 3 ? cursor : entityCursor, total = phase < 3 ? volume : entities.size();
        if (phase == 2 && kind == Kind.PASTE && !pasteWithoutUpdates) {
            total *= 2;
            if (metadataPassComplete) completed += volume;
        }
        task.update(stage, completed, total, blockCount, entityCount);
    }

    @Override public void validate(World world) {
        SchematicLimits.worldBounds(world, x, y, z, (long) x + width - 1, (long) y + height - 1, (long) z + length - 1);
    }

    private boolean restoreMetadata(WorldServer world, int wx, int wy, int wz, Block block, int meta) {
        if (world.getBlock(wx, wy, wz) != block) return false;
        int stored = world.getBlockMetadata(wx, wy, wz);
        // Placement callbacks may change this block's facing when another block is placed later.
        if (silentPlacement == null && stored != meta && stored != (meta & 15)) {
            world.setBlockMetadataWithNotify(wx, wy, wz, meta, 2);
            stored = world.getBlockMetadata(wx, wy, wz);
        }
        // Without EndlessIDs the world keeps only the low 4 bits of extended metadata.
        return world.getBlock(wx, wy, wz) == block && (stored == meta || stored == (meta & 15));
    }

    private static String blockState(Block block, int metadata) {
        return GameData.getBlockRegistry().getNameForObject(block) + ":" + metadata;
    }

    /** Process one cell/entity, returning true only when all phases are finished. */
    public boolean step(WorldServer world) {
        if (!worldValidated) { validate(world); worldValidated = true; }
        if (cancelled && phase < 2) { phase = 2; cursor = 0; }
        if (!entitiesRemoved) {
            entitiesRemoved = true;
            if (!cancelled) removeEntities(world);
        }
        if (phase < 3) {
            if (cursor == volume) {
                cursor = 0;
                if (phase == 2 && !metadataPassComplete) metadataPassComplete = true;
                else phase++;
                return false;
            }
            int index = cursor++;
            if (kind != Kind.PASTE) return stepCell(world, index);
            try { return stepCell(world, index); }
            catch (RuntimeException | LinkageError error) { recordBlockFailure(index, error); return false; }
        }
        if (cancelled) return true;
        if (entityCursor == entities.size()) { completedTraversal = true; return true; }
        if (kind != Kind.PASTE) return stepEntity(world);
        try { return stepEntity(world); }
        catch (RuntimeException | LinkageError error) {
            failedEntities++;
            rememberFailure(error);
            return false;
        }
    }

    private boolean stepCell(WorldServer world, int index) {
        if (failedBlocks.get(index) || (selected != null && !selected.get(index))) return false;
        int wx = x + index % width, wz = z + index / width % length, wy = y + index / width / length;
        Block block = kind == Kind.PASTE ? GameData.getBlockRegistry().getObjectById(blocks[index] & 0xffff) : replacement;
        int meta = kind == Kind.PASTE ? metadata[index] & 0xffff : replacementMeta;
        if (block == null) return false;
        if (kind == Kind.PASTE && com.github.lunatrius.schematica.compat.TileNBTCompat.isTransientBlock(block)) return false;
        if (phase == 2) {
            if (!placed.get(index) || failedBlocks.get(index) || pasteWithoutUpdates) return false;
            // Later chest placement can turn the other half; preserve normal changes to other blocks.
            if (!metadataPassComplete) {
                if (block instanceof BlockChest && world.getBlock(wx, wy, wz) == block
                    && !restoreMetadata(world, wx, wy, wz, block, meta) && world.getBlock(wx, wy, wz) == block) {
                    throw new IllegalStateException("Could not restore pasted chest metadata at " + wx + ", " + wy + ", " + wz);
                }
                return false;
            }
            world.markBlockForUpdate(wx, wy, wz);
            world.notifyBlocksOfNeighborChange(wx, wy, wz, block);
            return false;
        }
        // Structural blocks first, then decorations. Neighbour notifications wait until phase 2.
        boolean structural = block.getMaterial().isSolid();
        if ((phase == 0) != structural) return false;
        if (kind == Kind.REPLACE && (world.getBlock(wx, wy, wz) != target
            || world.getBlockMetadata(wx, wy, wz) != targetMeta)) return false;
        if (kind == Kind.DELETE_PLACEMENT && !deletes(index, world, wx, wy, wz)) return false;
        if (!pastes(block, world.isAirBlock(wx, wy, wz))) return false;
        if (!block.hasTileEntity(meta) && world.getBlock(wx, wy, wz) == block
            && world.getBlockMetadata(wx, wy, wz) == meta) {
            if (kind == Kind.PASTE && LiquidLogged.present()
                && !Objects.equals(fluids.get(index), LiquidLogged.fluid(world, wx, wy, wz))) {
                pendingFluids.add(index);
                if (silentPlacement == null) storeFluids(world);
            }
            return false;
        }
        NBTTagCompound pasteTile = kind == Kind.PASTE ? tiles.get(index) : null;
        if (pasteTile != null) {
            pasteTile = CoordinateLinks.paste((NBTTagCompound) pasteTile.copy(), wx, wy, wz, world.provider.dimensionId);
            CoordinateLinks.prepareStationCopy(pasteTile, player);
            com.github.lunatrius.schematica.compat.TileNBTCompat.prepareCopy(pasteTile, player);
        }
        boolean written = false;
        if (silentPlacement != null) {
            silentPlacement.setBlock(world, wx, wy, wz, block, meta);
        } else {
            if (kind == Kind.PASTE) world.removeTileEntity(wx, wy, wz);
            boolean previous = world.restoringBlockSnapshots;
            try {
                world.restoringBlockSnapshots = true; // Suppress item drops from replaced inventories.
                written = world.setBlock(wx, wy, wz, block, meta, 2);
            } finally {
                world.restoringBlockSnapshots = previous;
            }
        }
        if (restoreMetadata(world, wx, wy, wz, block, meta)) {
            if (kind == Kind.PASTE && block.hasTileEntity(meta)) {
                NBTTagCompound tag = pasteTile;
                TileEntity tile;
                if (tag != null) {
                    tag.setInteger("x", wx); tag.setInteger("y", wy); tag.setInteger("z", wz);
                    tile = "savedMultipart".equals(tag.getString("id"))
                        ? ForgeMultipart.createFromNBT(tag, false) : TileEntity.createAndLoadEntity(tag);
                } else tile = block.createTileEntity(world, meta);
                if (tile == null) {
                    if (tag == null) throw new MessageException("schematica.message.edit.tile_factory_failed",
                        wx, wy, wz, blockState(block, meta));
                    throw new MessageException("schematica.message.edit.tile_failed",
                        wx, wy, wz, blockState(block, meta), tag.getString("id"));
                }
                tile.xCoord = wx; tile.yCoord = wy; tile.zCoord = wz;
                if (silentPlacement != null) silentPlacement.setTile(world, tile);
                else {
                    world.setTileEntity(wx, wy, wz, tile);
                    tile.markDirty();
                    ForgeMultipart.onPlaced(world, tile);
                }
            }
            if (kind == Kind.PASTE && LiquidLogged.present()) {
                pendingFluids.add(index);
                if (silentPlacement == null) storeFluids(world);
            }
            placed.set(index);
            blockCount++;
        } else {
            // Placement callbacks can remove unsupported blocks after a successful write.
            if (kind == Kind.PASTE && written && block != Blocks.air && world.isAirBlock(wx, wy, wz)) return false;
            throw new MessageException("schematica.message.edit.block_failed", wx, wy, wz, blockState(block, meta));
        }
        return false;
    }

    private boolean stepEntity(WorldServer world) {
        NBTTagCompound tag = (NBTTagCompound) entities.get(entityCursor++).copy();
        NBTTagList oldPos = tag.getTagList("Pos", 6);
        NBTTagList pos = new NBTTagList();
        double ex = oldPos.func_150309_d(0) + x;
        double ey = oldPos.func_150309_d(1) + y;
        double ez = oldPos.func_150309_d(2) + z;
        pos.appendTag(new NBTTagDouble(ex));
        pos.appendTag(new NBTTagDouble(ey));
        pos.appendTag(new NBTTagDouble(ez));
        tag.setTag("Pos", pos);
        com.github.lunatrius.schematica.compat.TileNBTCompat.prepareEntityCopy(tag, ex, ey, ez);
        if (tag.hasKey("TileX")) {
            tag.setInteger("TileX", tag.getInteger("TileX") + x);
            tag.setInteger("TileY", tag.getInteger("TileY") + y);
            tag.setInteger("TileZ", tag.getInteger("TileZ") + z);
        }
        tag.removeTag("UUIDMost"); tag.removeTag("UUIDLeast");
        Entity entity = EntityList.createEntityFromNBT(tag, world);
        if (entity != null && world.spawnEntityInWorld(entity)) entityCount++;
        else throw new MessageException("schematica.message.edit.entity_failed", tag.getString("id"));
        return false;
    }
}
