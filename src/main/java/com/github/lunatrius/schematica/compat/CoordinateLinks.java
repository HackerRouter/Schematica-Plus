// Block positions mod tile entities keep in their saved NBT, moved and turned with the schematic, by HackerRouter, 2026.
package com.github.lunatrius.schematica.compat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.github.lunatrius.schematica.api.ISchematic;

import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagDouble;
import net.minecraft.nbt.NBTTagIntArray;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagShort;
import net.minecraft.tileentity.TileEntity;

import com.github.lunatrius.schematica.util.SchematicTransform;

import cpw.mods.fml.relauncher.ReflectionHelper;

/**
 * Links to other blocks (bound relays and flowers, multiblock masters, quarry areas) are world positions in a tile's
 * NBT. A tile captured from the world gets them in the schematic's coordinates and the marker {@link #MARKER} (the
 * dimension it was saved in); they are then moved with the tile's x/y/z, turned with the schematic and put back in
 * world coordinates when pasted. Tiles without the marker (files from before, other tools) are left alone.
 */
public final class CoordinateLinks {
    public static final String MARKER = "SchematicaLinkDim";

    private static final String EXTERNAL_REMOTE = "SchematicaRemoteTargetFixed";

    static final class Spec {
        /** Compound holding the keys ("" for the tile's own tag). */
        final String path;
        /** Key names, %d for numbered lists; y is null for positions on the tile's own layer. */
        final String x, y, z;
        final boolean box;
        /** Dimension of the linked block; links into another dimension are left alone. */
        final String dimension;
        /**
         * path ("compound/list" for a list in a compound) is a list of compounds whose int array x holds x, y and z
         * (or dimension, x, y and z), or with y set, keys x, y and z (in a compound of the entry for "compound/key").
         */
        final boolean list;

        Spec(String path, String x, String y, String z, boolean box, String dimension) {
            this(path, x, y, z, box, dimension, false);
        }

        /** x and z are int arrays holding the minimum and maximum corner. */
        final boolean arrays;
        final boolean relative;
        final boolean turns;
        final char machine;

        Spec(String path, String x, String y, String z, boolean box, String dimension, boolean list) {
            this(path, x, y, z, box, dimension, list, false);
        }

        Spec(String path, String x, String y, String z, boolean box, String dimension, boolean list, boolean arrays) {
            this.path = path; this.x = x; this.y = y; this.z = z; this.box = box; this.dimension = dimension; this.list = list;
            this.arrays = arrays;
            this.relative = false;
            this.turns = false;
            this.machine = 0;
        }

        private Spec(Spec base, boolean relative, boolean turns) {
            this(base, relative, turns, (char) 0);
        }

        private Spec(Spec base, boolean relative, boolean turns, char machine) {
            this.path = base.path; this.x = base.x; this.y = base.y; this.z = base.z; this.box = base.box;
            this.dimension = base.dimension; this.list = base.list; this.arrays = base.arrays; this.relative = relative;
            this.turns = turns; this.machine = machine;
        }
    }

    private static final Map<String, List<Spec>> RULES = new HashMap<>();
    private static Map<?, ?> idToClass;

    static {
        // Thaumcraft mirrors and the light blocks of arcane lamps
        add("thaumcraft.common.tiles.TileMirror", point("", "linkX", "linkY", "linkZ", "linkDim"));
        add("thaumcraft.common.tiles.TileMirrorEssentia", point("", "linkX", "linkY", "linkZ", "linkDim"));
        add("thaumcraft.common.tiles.TileArcaneLampLight", triple("source"));
        // Botania light relays and flowers bound to spreaders, pools and (spectranthemum) a target
        add("vazkii.botania.common.block.tile.TileLightRelay", triple("bind"));
        add("vazkii.botania.common.block.tile.TileSpecialFlower", point("subTileCmp", "collectorX", "collectorY", "collectorZ", null),
            point("subTileCmp", "poolX", "poolY", "poolZ", null), point("subTileCmp", "bindX", "bindY", "bindZ", null));
        // Thaumic Tinkerer mobilizer relays (same layer)
        add("thaumic.tinkerer.common.block.tile.TileEntityRelay", point("", "PartnerX", null, "PartnerZ", null));
        add("thaumic.tinkerer.common.block.tile.transvector.TileTransvector", point("", "xt", "yt", "zt", null));
        add("thaumic.tinkerer.common.block.tile.TileEntityMobilizer", point("", "FirstRelayX", null, "FirstRelayZ", null),
            point("", "SecondRelayX", null, "SecondRelayZ", null));
        add("thaumic.tinkerer.common.block.tile.kami.TileWarpGate",
            new Spec("Items", "tag/x", "tag/y", "tag/z", false, "tag/dim", true));
        add("portalgun.common.tileentity.TileEntityPortalMod", point("", "tepPairX", "tepPairY", "tepPairZ", null),
            point("", "tepLinkX", "tepLinkY", "tepLinkZ", null), point("", "spPairX", "spPairY", "spPairZ", null));
        add("portalgun.common.tileentity.TileEntityAFP", point("", "pairX", "pairY", "pairZ", null));
        add("portalgun.common.tileentity.TileEntityHEP", point("", "hepOriginX", "hepOriginY", "hepOriginZ", null));
        add("icbm.classic.content.machines.launcher.TileLauncherPrefab", point("target", "x", "y", "z", null));
        // Galacticraft beam reflectors and receivers, multiblock parts (also Galaxy Space solar panels), Stargate rings and DHDs, Ra's mothership boosters
        add("micdoodle8.mods.galacticraft.planets.asteroids.tile.TileEntityBeamOutput", triple("Target"));
        add("micdoodle8.mods.galacticraft.core.tile.TileEntityMulti", point("mainBlockPosition", "x", "y", "z", null));
        add("micdoodle8.mods.galacticraft.planets.asteroids.tile.TileEntityTelepadFake", point("mainBlockPosition", "x", "y", "z", null));
        add("gcewing.sg.tileentities.SGBaseTE", triple("linked"));
        add("gcewing.sg.guis.DHDTE", triple("linked"));
        add("gcewing.sg.tileentities.SGRingTE", triple("base"));
        add("de.katzenpapst.amunra.tile.TileEntityMothershipEngineBooster", triple("master"));
        // Single links: wireless lever, EnderIO light nodes, Malisis door parts, Nuclear Control extenders, signal terminals
        add("lumien.randomthings.TileEntities.TileEntityWirelessLever", triple("target"));
        add("crazypants.enderio.machine.light.TileLightNode", triple("parent"));
        for (String tile : new String[] {"core.tileentity.MultiBlockTileEntity", "doors.door.tileentity.RustyHatchTileEntity",
            "doors.door.tileentity.ForcefieldTileEntity"}) {
            add("net.malisis." + tile, point("multiBlock", "x", "y", "z", null));
        }
        add("net.malisis.doors.door.tileentity.MultiTile", triple("mainBlock"));
        add("shedar.mods.ic2.nuclearcontrol.tileentities.TileEntityInfoPanelExtender", triple("core"));
        // Galacticraft arc lamps' lit air blocks
        add("micdoodle8.mods.galacticraft.core.tile.TileEntityArclamp", new Spec("AirBlocks", "x", "y", "z", false, null, true));
        // Nuclear Control screens spanning several panels; sensor cards in panels, range triggers and remote thermometers
        // keep their target in the card's tag
        Spec cards = new Spec("Items", "tag/x", "tag/y", "tag/z", false, null, true);
        add("shedar.mods.ic2.nuclearcontrol.tileentities.TileEntityInfoPanel", new Spec("screenData", "minX", "minY", "minZ", true, null), cards);
        add("shedar.mods.ic2.nuclearcontrol.tileentities.TileEntityRangeTrigger", cards);
        add("shedar.mods.ic2.nuclearcontrol.tileentities.TileEntityRemoteThermo", cards);
        add("tmechworks.blocks.logic.SignalTerminalLogic", point("", "BusX", "BusY", "BusZ", null));
        // Draconic Evolution energy relays/transceivers and reactor parts
        add("com.brandon3055.draconicevolution.common.tileentities.energynet.TileRemoteEnergyBase",
            point("", "X_LinkedDevice_%d", "Y_LinkedDevice_%d", "Z_LinkedDevice_%d", null));
        add("com.brandon3055.draconicevolution.common.tileentities.multiblocktiles.reactor.TileReactorStabilizer",
            point("", "X_Master", "Y_Master", "Z_Master", null));
        add("com.brandon3055.draconicevolution.common.tileentities.multiblocktiles.reactor.TileReactorEnergyInjector",
            point("", "X_Master", "Y_Master", "Z_Master", null));
        // BuildCraft: quarry, filler, builder and architect areas, the quarry's target and head, markers
        Spec area = new Spec("box", "xMin", "yMin", "zMin", true, null);
        add("buildcraft.builders.TileQuarry", area, triple("target"), point("", "headPosX", "headPosY", "headPosZ", null));
        add("buildcraft.builders.TileFiller", area);
        add("buildcraft.builders.TileBuilder", area);
        add("buildcraft.builders.TileArchitect", area);
        add("buildcraft.core.TilePathMarker", point("", "x0", "y0", "z0", null), point("", "x1", "y1", "z1", null));
        add("buildcraft.core.TileMarker", point("vectO", "i", "j", "k", null), point("vect0", "i", "j", "k", null),
            point("vect1", "i", "j", "k", null), point("vect2", "i", "j", "k", null));
        // Automagy: links to inventories, mirrors, targets and the inventarium's nodes and memory users
        String automagy = "tuhljin.automagy.tiles.";
        for (String tile : new String[] {"TileEntityGolemTaskmaster", "TileEntityRemoteComparator", "TileEntityRequisitionTome",
            "TileEntityUnseenScribe", "TileEntityMirrorMultiDest"}) {
            add(automagy + tile, triple("link"));
        }
        add(automagy + "TileEntityTallyBase", triple("target"));
        add(automagy + "TileEntityVisReader", triple("target"));
        add(automagy + "TileEntityNethermind", triple("currentRune"));
        add(automagy + "TileEntityRedcrystalMerc", point("", "mirrorX", "mirrorY", "mirrorZ", "mirrorDim"),
            point("", "mirrorLinkedX", "mirrorLinkedY", "mirrorLinkedZ", "mirrorLinkedDim"));
        add(automagy + "TileEntityMobLure", point("", null, "yTop", null, null), point("", null, "yBottom", null, null));
        add(automagy + "TileEntityThaumostaticController", point("", null, "spireY", null, null));
        add(automagy + "TileEntityThaumostaticPylon", point("", null, "bossY", null, null));
        add(automagy + "TileEntityInventarium", new Spec("Nodes", "pos", null, null, false, null, true),
            new Spec("MemoryUsers", "pos", null, null, false, null, true));
        // Railcraft signals, signal boxes and switch motors: paired controllers/receivers/block signals, cached tracks,
        // the signals Computronics digital boxes keep aspects for
        Spec[] signals = {new Spec("controller/pairings", "coords", null, null, false, null, true),
            new Spec("receiver/pairings", "coords", null, null, false, null, true),
            new Spec("SignalBlock/pairings", "coords", null, null, false, null, true),
            new Spec("SignalBlock/trackCache", "key/x", "key/y", "key/z", false, "key/dim", true),
            new Spec("SignalBlock/trackCache", "value/x", "value/y", "value/z", false, "value/dim", true),
            new Spec("controller/aspects", "coords", null, null, false, null, true), new Spec("receiver/aspects", "coords", null, null, false, null, true)};
        for (String tile : new String[] {"TileSignalBase", "TileBoxBase", "TileSwitchBase"}) add("mods.railcraft.common.blocks.signals." + tile, signals);
        // Tinkers' smeltery parts (Mantle servants) and the smeltery's inner area, Draconic portal blocks, Adventure
        // Backpack sleeping bags, Railcraft world anchors and Galacticraft launch controllers (their own last position)
        add("mantle.blocks.abstracts.MultiServantLogic", point("", "xCenter", "yCenter", "zCenter", null));
        add("tconstruct.smeltery.logic.SmelteryLogic", new Spec("", "MinPos", null, "MaxPos", true, null, false, true));
        add("com.brandon3055.draconicevolution.common.tileentities.multiblocktiles.TilePortalBlock", triple("Master"));
        add("com.darkona.adventurebackpack.block.TileAdventureBackpack", point("", "sbx", "sby", "sbz", null));
        add("mods.railcraft.common.blocks.machine.alpha.TileAnchorWorld", triple("prev"));
        add("micdoodle8.mods.galacticraft.planets.mars.tile.TileEntityLaunchController", triple("ChunkLoaderTile"));
        // Storage Drawers controller slaves: their controller
        add("com.jaquadro.minecraft.storagedrawers.block.tile.TileEntitySlave", point("Controller", "x", "y", "z", null));
        // Extra Utilities energy nodes: the receivers they found
        add("com.rwtema.extrautils.tileentity.transfernodes.TileEntityTransferNodeEnergy", point("", "cx%d", "cy%d", "cz%d", null));
        for (String tile : new String[] {"TileAccessHatch", "TileFluidPort", "TileReactorChamber", "TileRedstonePort", "TileThermalSensor"}) {
            add("com.recursive_pineapple.nuclear_horizons.reactors.tile." + tile, offset("", "reactorRelX", "reactorRelY", "reactorRelZ"));
        }
        String galaxia = "com.gtnewhorizons.galaxia.registry.celestial.station.";
        add(galaxia + "TileStationBase", new Spec("airlocks", "x", "y", "z", false, null, true), new Spec("plugs", "x", "y", "z", false, null, true));
        add(galaxia + "TileStation", new Spec("attachments", "x", "y", "z", false, null, true));
        add(galaxia + "TileEntityAirlock", new Spec("stationControllers", "x", "y", "z", false, null, true));
        String excess = "com.fouristhenumber.utilitiesinexcess.common.tileentities.";
        add(excess + "TileEntityVoidQuarry", new Spec(point("", "dx", "dy", "dz", null), false, false, 'q'));
        add(excess + "TileEntitySmartPump", new Spec(point("", "chunkX", "currentY", "chunkZ", null), false, false, 'p'));
        add("remoteio.common.tile.TileRemoteInterface", point("position", "x", "y", "z", "dimension"), quarterTurns("axisY"));
        add("gravisuite.TileEntityRelocatorPortal", new Spec(point("", "parentPosX", "parentPosY", "parentPosZ", "parentDimId"), false, false, 'r'));
        add("mcjty.rftools.blocks.spaceprojector.BuilderTileEntity",
            new Spec("", "minBox", null, "maxBox", true, null, false, true),
            new Spec("", "scan", null, "scan", true, null, false, true));
        add("mcjty.rftools.blocks.spaceprojector.SpaceChamberControllerTileEntity",
            new Spec("", "minCorner", null, "maxCorner", true, null, false, true));
        add("mcjty.rftools.blocks.teleporter.MatterTransmitterTileEntity",
            new Spec("", "dest", null, "dest", true, "dim", false, true));
        add("mcjty.rftools.blocks.screens.ScreenControllerTileEntity",
            new Spec("", "screensx", "screensy", "screensz", false, null, false, true));
        add("mekanism.common.tile.TileEntityBoundingBlock", triple("main"));
        add("mekanism.common.tile.TileEntityDigitalMiner", new Spec("", null, "minY", "maxY", true, null, false));
        add("defense.common.tile.TileLauncherPrefab", point("target", "x", "y", "z", null));
        add("com.hbm.tileentity.network.TileEntityPylonBase", new Spec("", "con%d", null, null, false, null, false, true));
        add("zmaster587.libVulpes.tile.TilePointer", triple("master"));
        add("matteroverdrive.tile.TileEntityBoundingBox", point("", "bp_i", "bp_j", "bp_k", null));
        add("net.geforcemods.securitycraft.tileentity.TileEntityFrame", new Spec(point("", "cameraLoc", null, null, null), false, false, 's'));
        add("pneumaticCraft.common.tileentity.TileEntityPressureChamberWall", triple("valve"));
        add("de.ellpeck.actuallyadditions.mod.tile.TileEntityPhantomface",
            point("", "XCoordOfTileStored", "YCoordOfTileStored", "ZCoordOfTileStored", "WorldOfTileStored"));
        add("com.cout970.magneticraft.tileentity.multiblock.TileMB_Base",
            new Spec("", "core", null, "core", true, null, false, true));
        add("com.cout970.magneticraft.tileentity.shelf.TileShelfFiller",
            offset("", "offsetX", "offsetY", "offsetZ"));
        add("com.cout970.magneticraft.tileentity.pole.TileElectricPoleTier1",
            new Spec("connect", "Start_x", "Start_y", "Start_z", false, null, true),
            new Spec("connect", "End_x", "End_y", "End_z", false, null, true));
        add("com.mia.props.common.TileProps", new Spec("slaves", null, null, null, false, null, true, true));
        add("com.mia.props.common.TileFake", new Spec("", "master", null, "master", true, null, false, true));
    }

    private CoordinateLinks() {}

    private static Spec triple(String prefix) { return point("", prefix + "X", prefix + "Y", prefix + "Z", null); }

    private static Spec point(String path, String x, String y, String z, String dimension) {
        return new Spec(path, x, y, z, false, dimension);
    }

    private static Spec offset(String path, String x, String y, String z) {
        return new Spec(point(path, x, y, z, null), true, false);
    }

    private static Spec quarterTurns(String key) {
        return new Spec(point("", null, key, null, null), false, true);
    }

    private static void add(String type, Spec... specs) {
        List<Spec> list = new ArrayList<>();
        Collections.addAll(list, specs);
        RULES.put(type, list);
    }

    static List<Spec> specs(Class<?> type) {
        List<Spec> result = new ArrayList<>();
        for (Class<?> parent = type; parent != null; parent = parent.getSuperclass()) {
            List<Spec> specs = RULES.get(parent.getName());
            if (specs != null) result.addAll(specs);
        }
        return result;
    }

    /** The rules for a tile type name, for tests. */
    static List<Spec> rulesFor(String type) { return RULES.getOrDefault(type, new ArrayList<>()); }

    public static boolean has(TileEntity tile) { return tile != null && !specs(tile.getClass()).isEmpty(); }

    public static boolean local(NBTTagCompound tag) { return tag != null && tag.hasKey(MARKER); }

    /** The links of a tile captured from the world, in the coordinates of a schematic whose origin is at (ox, oy, oz). */
    public static void capture(TileEntity tile, NBTTagCompound tag, int ox, int oy, int oz) {
        capture(tile, tag, ox, oy, oz, null);
    }

    public static void capture(TileEntity tile, NBTTagCompound tag, int ox, int oy, int oz, ISchematic selection) {
        List<Spec> specs = specs(tile.getClass());
        if (specs.isEmpty()) return;
        int dimension = tile.hasWorldObj() && tile.getWorldObj().provider != null ? tile.getWorldObj().provider.dimensionId : 0;
        tag.setInteger(MARKER, dimension);
        if (selection != null && Reflect.is(tile, "remoteio.common.tile.TileRemoteInterface") && tag.hasKey("position", 10)) {
            NBTTagCompound pos = tag.getCompoundTag("position");
            if (pos.getInteger("dimension") != dimension || !selection.containsBlock(pos.getInteger("x") - ox,
                pos.getInteger("y") - oy, pos.getInteger("z") - oz)) tag.setBoolean(EXTERNAL_REMOTE, true);
        }
        List<Spec> captured = new ArrayList<>();
        for (Spec spec : specs) if (spec.machine != 'p') captured.add(spec);
        apply(captured, tag, p -> new double[] {p[0] - ox, p[1] - oy, p[2] - oz}, (char) 0);
    }

    /** Moves the links of a schematic tile whose x/y/z moves by (dx, dy, dz). */
    public static void shift(TileEntity tile, NBTTagCompound tag, int dx, int dy, int dz) {
        if (local(tag)) shift(specs(tile.getClass()), tag, dx, dy, dz);
    }

    static void shift(List<Spec> specs, NBTTagCompound tag, int dx, int dy, int dz) {
        if (dx != 0 || dy != 0 || dz != 0) apply(specs, tag, p -> new double[] {p[0] + dx, p[1] + dy, p[2] + dz}, (char) 0);
    }

    /** Turns the links of a schematic tile with the schematic (sizes before the operation). */
    public static void transform(TileEntity tile, NBTTagCompound tag, char operation, int width, int height, int length) {
        if (local(tag)) transform(specs(tile.getClass()), tag, operation, width, height, length);
    }

    static void transform(List<Spec> specs, NBTTagCompound tag, char operation, int width, int height, int length) {
        apply(specs, tag, p -> SchematicTransform.point(operation, p[0], p[1], p[2], width - 1, height - 1, length - 1),
            operation);
    }

    /** Places marked tile links at the destination position and dimension, preserving links into other dimensions. */
    public static NBTTagCompound paste(NBTTagCompound tag, int x, int y, int z, int dimension) {
        if (!local(tag)) return tag;
        Class<?> type = typeOf(tag.getString("id"));
        return paste(type == null ? Collections.emptyList() : specs(type), tag, x, y, z, dimension);
    }

    static NBTTagCompound paste(List<Spec> specs, NBTTagCompound tag, int x, int y, int z, int dimension) {
        if (!local(tag)) return tag;
        int dx = x - tag.getInteger("x"), dy = y - tag.getInteger("y"), dz = z - tag.getInteger("z");
        apply(specs, tag, p -> new double[] {p[0] + dx, p[1] + dy, p[2] + dz}, (char) 0, dimension);
        for (Spec spec : specs) {
            if (spec.machine != 'q') continue;
            NBTTagList next = tag.getTagList("nextAreas", 10);
            for (int i = 0; i < next.tagCount(); i++) {
                if (next.getCompoundTagAt(i).hasKey("SchematicaQuarryY")) {
                    throw new IllegalArgumentException("The rotated quarry areas require different height ranges");
                }
            }
        }
        tag.removeTag(EXTERNAL_REMOTE);
        tag.removeTag(MARKER);
        return tag;
    }

    /** A world tile's NBT moved from its x/y/z to (x, y, z) within the world. */
    public static void move(TileEntity tile, NBTTagCompound tag, int x, int y, int z) {
        List<Spec> specs = specs(tile.getClass());
        if (!specs.isEmpty()) {
            boolean marked = tag.hasKey(MARKER);
            if (!marked) tag.setInteger(MARKER, tile.hasWorldObj() && tile.getWorldObj().provider != null ? tile.getWorldObj().provider.dimensionId : 0);
            shift(specs, tag, x - tag.getInteger("x"), y - tag.getInteger("y"), z - tag.getInteger("z"));
            if (!marked) tag.removeTag(MARKER);
        }
    }

    public static void prepareStationCopy(NBTTagCompound tag, java.util.UUID player) {
        if (Reflect.type(typeOf(tag.getString("id")), "com.gtnewhorizons.galaxia.registry.celestial.station.TileStation") == null) return;
        try {
            Class<?> teams = Class.forName("com.gtnewhorizons.galaxia.compat.teams.GTTeamsCompat");
            java.util.UUID team = (java.util.UUID) teams.getMethod("getTeam", java.util.UUID.class).invoke(null, player);
            resetStation(tag, team);
        } catch (ReflectiveOperationException | LinkageError error) {
            throw new IllegalStateException("Could not resolve the station owner's team", error);
        }
    }

    static void resetStation(NBTTagCompound tag, java.util.UUID team) {
        for (String key : new String[] {"backingStationMost", "backingStationLeast", "controllerFlag", "structureValid",
            "proximityBlocked", "ownerMost", "ownerLeast"}) tag.removeTag(key);
        if (team != null) {
            tag.setLong("ownerMost", team.getMostSignificantBits());
            tag.setLong("ownerLeast", team.getLeastSignificantBits());
        }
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

    private interface Mapping { double[] map(double[] point); }

    /**
     * Maps every position of the specs (operation 0 for a move). Positions without a y (on the tile's layer) skip
     * X, Z and y; y-only positions (in the tile's column) skip X and Z.
     */
    private static void apply(List<Spec> specs, NBTTagCompound root, Mapping mapping, char operation) {
        apply(specs, root, mapping, operation, root.getInteger(MARKER));
    }

    private static void apply(List<Spec> specs, NBTTagCompound root, Mapping mapping, char operation, int destination) {
        boolean vertical = operation != 0 && "XZy".indexOf(operation) >= 0, tilting = operation == 'X' || operation == 'Z';
        int dimension = root.getInteger(MARKER);
        double[] origin = operation == 0 ? null : mapping.map(new double[] {0, 0, 0});
        for (Spec spec : specs) {
            if (spec.machine == 'q') {
                quarry(root, mapping, operation);
                continue;
            }
            if (spec.machine == 'p') {
                restartPump(root);
                continue;
            }
            if (spec.machine == 'r') {
                clearRelocatorPortal(root);
                continue;
            }
            if (spec.machine == 's') {
                securityCameraLoc(root, mapping, dimension, destination);
                continue;
            }
            if (root.getBoolean(EXTERNAL_REMOTE) && "position".equals(spec.path)) continue;
            if (spec.turns) {
                if (root.getBoolean(EXTERNAL_REMOTE)) {
                    if (operation == 'Y' && root.hasKey(spec.y)) root.setInteger(spec.y, (root.getInteger(spec.y) + 3) & 3);
                } else if ((operation == 'x' || operation == 'z') && root.hasKey(spec.y)) root.setInteger(spec.y, (4 - (root.getInteger(spec.y) & 3)) & 3);
                continue;
            }
            if (spec.relative) {
                if (operation != 0) vector(root, spec, mapping, origin);
                continue;
            }
            if (spec.list) {
                if (spec.arrays) intArrayList(root, spec, mapping);
                else positions(root, spec, mapping, dimension, destination);
                continue;
            }
            NBTTagCompound tag = spec.path.isEmpty() ? root : root.hasKey(spec.path, 10) ? root.getCompoundTag(spec.path) : null;
            if (spec.arrays) {
                if (tag != null) {
                    if (spec.y != null) parallelArrays(tag, spec, mapping);
                    else if (spec.z == null) numberedArrays(tag, spec, mapping);
                    else arrayBox(tag, spec, mapping, dimension, destination);
                }
                continue;
            }
            if (tag == null || spec.y == null && vertical || spec.x == null && tilting) continue;
            if (spec.dimension != null && tag.hasKey(spec.dimension) && tag.getInteger(spec.dimension) != dimension) continue;
            if (spec.box) {
                box(tag, spec, mapping);
                continue;
            }
            if (spec.x == null) {
                if (tag.hasKey(spec.y) && number(tag, spec.y) >= 0) put(tag, spec.y, mapping.map(new double[] {0, number(tag, spec.y), 0})[1]);
                continue;
            }
            boolean list = spec.x.contains("%d");
            for (int i = 0; ; i++) {
                String x = String.format(spec.x, i), z = String.format(spec.z, i), y = spec.y == null ? null : String.format(spec.y, i);
                if (!tag.hasKey(x) || !tag.hasKey(z) || y != null && !tag.hasKey(y)) break;
                double py = y == null ? 0 : number(tag, y);
                if (py >= 0) {
                    double[] moved = mapping.map(new double[] {number(tag, x), py, number(tag, z)});
                    put(tag, x, moved[0]);
                    if (y != null) put(tag, y, moved[1]);
                    put(tag, z, moved[2]);
                    if (spec.dimension != null && tag.hasKey(spec.dimension)) tag.setInteger(spec.dimension, destination);
                }
                if (!list) break;
            }
        }
    }

    static void restartPump(NBTTagCompound tag) {
        if (!tag.hasKey("currentY")) return;
        tag.setInteger("currentY", Integer.MIN_VALUE);
        tag.setByte("xInChunk", (byte) 0);
        tag.setByte("zInChunk", (byte) 0);
        tag.setByte("currentChunk", (byte) 0);
        tag.setBoolean("finished", false);
    }

    static void clearRelocatorPortal(NBTTagCompound tag) {
        tag.setBoolean("parentPortal", false);
        tag.removeTag("parentDimId");
        tag.removeTag("parentPosX");
        tag.removeTag("parentPosY");
        tag.removeTag("parentPosZ");
        tag.removeTag("entityList");
        if (tag.hasKey("timerTicks")) tag.setInteger("timerTicks", 0);
    }

    private static void securityCameraLoc(NBTTagCompound tag, Mapping mapping, int dimension, int destination) {
        if (!tag.hasKey("cameraLoc", 8)) return;
        String[] parts = tag.getString("cameraLoc").trim().split("\\s+");
        if (parts.length != 4) return;
        try {
            int cx = Integer.parseInt(parts[0]);
            int cy = Integer.parseInt(parts[1]);
            int cz = Integer.parseInt(parts[2]);
            int dim = Integer.parseInt(parts[3]);
            if (dim != dimension) return;
            double[] moved = mapping.map(new double[] {cx, cy, cz});
            tag.setString("cameraLoc", (int) Math.round(moved[0]) + " " + (int) Math.round(moved[1]) + " " + (int) Math.round(moved[2]) + " " + destination);
        } catch (NumberFormatException ignored) {}
    }

    private static int[] quarryArea(NBTTagCompound holder, Mapping mapping, int lowY, int highY) {
        NBTTagCompound area = holder.getCompoundTag("area");
        double[] a = mapping.map(new double[] {area.getInteger("lowX"), lowY, area.getInteger("lowZ")});
        double[] b = mapping.map(new double[] {area.getInteger("highX"), highY, area.getInteger("highZ")});
        area.setInteger("lowX", (int) Math.min(a[0], b[0]));
        area.setInteger("lowZ", (int) Math.min(a[2], b[2]));
        area.setInteger("highX", (int) Math.max(a[0], b[0]));
        area.setInteger("highZ", (int) Math.max(a[2], b[2]));
        return new int[] {(int) Math.min(a[1], b[1]), (int) Math.max(a[1], b[1])};
    }

    private static void quarry(NBTTagCompound tag, Mapping mapping, char operation) {
        if (!tag.hasKey("area", 10) || !tag.hasKey("lowerYBound") || !tag.hasKey("upperYBound")) return;
        int low = tag.getInteger("lowerYBound"), high = tag.getInteger("upperYBound");
        int[] bounds = quarryArea(tag, mapping, low, high);
        tag.setInteger("lowerYBound", bounds[0]);
        tag.setInteger("upperYBound", bounds[1]);
        NBTTagList next = tag.getTagList("nextAreas", 10);
        for (int i = 0; i < next.tagCount(); i++) {
            NBTTagCompound holder = next.getCompoundTagAt(i);
            if (!holder.hasKey("area", 10)) continue;
            int[] saved = holder.getIntArray("SchematicaQuarryY");
            int[] turned = quarryArea(holder, mapping, saved.length == 2 ? saved[0] : low, saved.length == 2 ? saved[1] : high);
            if (java.util.Arrays.equals(turned, bounds)) holder.removeTag("SchematicaQuarryY");
            else holder.setIntArray("SchematicaQuarryY", turned);
        }
        if (operation == 0) {
            double[] cursor = mapping.map(new double[] {tag.getInteger("dx"), tag.getInteger("dy"), tag.getInteger("dz")});
            tag.setInteger("dx", (int) Math.round(cursor[0]));
            tag.setInteger("dy", (int) Math.round(cursor[1]));
            tag.setInteger("dz", (int) Math.round(cursor[2]));
            return;
        }
        NBTTagCompound area = tag.getCompoundTag("area");
        tag.setInteger("dx", area.getInteger("lowX"));
        tag.setInteger("dy", tag.getInteger("upperYBound"));
        tag.setInteger("dz", area.getInteger("lowZ"));
    }

    private static void vector(NBTTagCompound root, Spec spec, Mapping mapping, double[] origin) {
        NBTTagCompound tag = spec.path.isEmpty() ? root : root.hasKey(spec.path, 10) ? root.getCompoundTag(spec.path) : null;
        if (tag == null || !tag.hasKey(spec.x) || !tag.hasKey(spec.y) || !tag.hasKey(spec.z)) return;
        double[] moved = mapping.map(new double[] {number(tag, spec.x), number(tag, spec.y), number(tag, spec.z)});
        put(tag, spec.x, moved[0] - origin[0]);
        put(tag, spec.y, moved[1] - origin[1]);
        put(tag, spec.z, moved[2] - origin[2]);
    }

    private static void intArrayList(NBTTagCompound root, Spec spec, Mapping mapping) {
        NBTTagCompound holder = root;
        String path = spec.path;
        int split = path.lastIndexOf('/');
        if (split >= 0) {
            if (!root.hasKey(path.substring(0, split), 10)) return;
            holder = root.getCompoundTag(path.substring(0, split));
            path = path.substring(split + 1);
        }
        if (!holder.hasKey(path, 9)) return;
        NBTTagList list = holder.getTagList(path, 11);
        NBTTagList updated = new NBTTagList();
        for (int i = 0; i < list.tagCount(); i++) {
            int[] pos = list.func_150306_c(i);
            if (pos.length != 3) {
                updated.appendTag(new NBTTagIntArray(pos.clone()));
                continue;
            }
            double[] moved = mapping.map(new double[] {pos[0], pos[1], pos[2]});
            updated.appendTag(new NBTTagIntArray(new int[] {
                (int) Math.round(moved[0]), (int) Math.round(moved[1]), (int) Math.round(moved[2])}));
        }
        holder.setTag(path, updated);
    }

    private static void positions(NBTTagCompound root, Spec spec, Mapping mapping, int dimension, int destination) {
        NBTTagCompound holder = root;
        String path = spec.path;
        int split = path.lastIndexOf('/');
        if (split >= 0) {
            if (!root.hasKey(path.substring(0, split), 10)) return;
            holder = root.getCompoundTag(path.substring(0, split));
            path = path.substring(split + 1);
        }
        NBTTagList list = holder.getTagList(path, 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entry = list.getCompoundTagAt(i);
            if (spec.y != null) {
                int slash = spec.x.lastIndexOf('/');
                if (slash >= 0) {
                    if (!entry.hasKey(spec.x.substring(0, slash), 10)) continue;
                    entry = entry.getCompoundTag(spec.x.substring(0, slash));
                }
                String x = spec.x.substring(slash + 1), y = spec.y.substring(slash + 1), z = spec.z.substring(slash + 1);
                String dim = spec.dimension == null ? null : spec.dimension.substring(spec.dimension.lastIndexOf('/') + 1);
                if (!entry.hasKey(x) || !entry.hasKey(y) || !entry.hasKey(z) || entry.getInteger(y) < 0) continue;
                if (dim != null && entry.hasKey(dim) && entry.getInteger(dim) != dimension) continue;
                double[] moved = mapping.map(new double[] {entry.getInteger(x), entry.getInteger(y), entry.getInteger(z)});
                put(entry, x, moved[0]);
                put(entry, y, moved[1]);
                put(entry, z, moved[2]);
                if (dim != null && entry.hasKey(dim)) entry.setInteger(dim, destination);
                continue;
            }
            int[] pos = entry.getIntArray(spec.x);
            // [x, y, z] or [dimension, x, y, z]
            int at = pos.length - 3;
            if (at != 0 && at != 1 || pos[at + 1] < 0 || at == 1 && pos[0] != dimension) continue;
            double[] moved = mapping.map(new double[] {pos[at], pos[at + 1], pos[at + 2]});
            int[] result = pos.clone();
            if (at == 1) result[0] = destination;
            for (int j = 0; j < 3; j++) result[at + j] = (int) Math.round(moved[j]);
            entry.setIntArray(spec.x, result);
        }
    }

    /** A box of the spec's minimum keys and the same keys with Min/min turned into Max/max. */
    private static void box(NBTTagCompound tag, Spec spec, Mapping mapping) {
        if (spec.x == null) {
            if (!tag.hasKey(spec.y) || !tag.hasKey(spec.z)) return;
            double a = mapping.map(new double[] {0, number(tag, spec.y), 0})[1];
            double b = mapping.map(new double[] {0, number(tag, spec.z), 0})[1];
            put(tag, spec.y, Math.min(a, b));
            put(tag, spec.z, Math.max(a, b));
            return;
        }
        String[] min = {spec.x, spec.y, spec.z}, max = new String[3];
        for (int i = 0; i < 3; i++) max[i] = min[i].replace("Min", "Max").replace("min", "max");
        for (String key : min) if (!tag.hasKey(key) || tag.getInteger(key) == Integer.MAX_VALUE) return;
        double[] a = mapping.map(new double[] {tag.getInteger(min[0]), tag.getInteger(min[1]), tag.getInteger(min[2])});
        double[] b = mapping.map(new double[] {tag.getInteger(max[0]), tag.getInteger(max[1]), tag.getInteger(max[2])});
        for (int i = 0; i < 3; i++) {
            tag.setInteger(min[i], (int) Math.round(Math.min(a[i], b[i])));
            tag.setInteger(max[i], (int) Math.round(Math.max(a[i], b[i])));
        }
    }

    private static void arrayBox(NBTTagCompound tag, Spec spec, Mapping mapping, int dimension, int destination) {
        if (spec.dimension != null && tag.hasKey(spec.dimension) && tag.getInteger(spec.dimension) != dimension) return;
        int[] min = tag.getIntArray(spec.x), max = tag.getIntArray(spec.z);
        if (min.length != 3 || max.length != 3) return;
        double[] a = mapping.map(new double[] {min[0], min[1], min[2]}), b = mapping.map(new double[] {max[0], max[1], max[2]});
        int[] low = new int[3], high = new int[3];
        for (int i = 0; i < 3; i++) {
            low[i] = (int) Math.round(Math.min(a[i], b[i]));
            high[i] = (int) Math.round(Math.max(a[i], b[i]));
        }
        tag.setIntArray(spec.x, low);
        tag.setIntArray(spec.z, high);
        if (spec.dimension != null && tag.hasKey(spec.dimension)) tag.setInteger(spec.dimension, destination);
    }

    private static void numberedArrays(NBTTagCompound tag, Spec spec, Mapping mapping) {
        for (int i = 0; ; i++) {
            String key = String.format(spec.x, i);
            if (!tag.hasKey(key, 11)) break;
            int[] pos = tag.getIntArray(key);
            if (pos.length != 3) continue;
            double[] moved = mapping.map(new double[] {pos[0], pos[1], pos[2]});
            tag.setIntArray(key, new int[] {(int) Math.round(moved[0]), (int) Math.round(moved[1]), (int) Math.round(moved[2])});
        }
    }

    private static void parallelArrays(NBTTagCompound tag, Spec spec, Mapping mapping) {
        if (!tag.hasKey(spec.x, 11) || !tag.hasKey(spec.y, 11) || !tag.hasKey(spec.z, 11)) return;
        int[] xs = tag.getIntArray(spec.x).clone();
        int[] ys = tag.getIntArray(spec.y).clone();
        int[] zs = tag.getIntArray(spec.z).clone();
        if (xs.length != ys.length || xs.length != zs.length) return;
        for (int i = 0; i < xs.length; i++) {
            double[] moved = mapping.map(new double[] {xs[i], ys[i], zs[i]});
            xs[i] = (int) Math.round(moved[0]);
            ys[i] = (int) Math.round(moved[1]);
            zs[i] = (int) Math.round(moved[2]);
        }
        tag.setIntArray(spec.x, xs);
        tag.setIntArray(spec.y, ys);
        tag.setIntArray(spec.z, zs);
    }

    private static double number(NBTTagCompound tag, String key) {
        NBTBase value = tag.getTag(key);
        return value instanceof NBTBase.NBTPrimitive ? ((NBTBase.NBTPrimitive) value).func_150286_g() : 0;
    }

    private static void put(NBTTagCompound tag, String key, double value) {
        NBTBase old = tag.getTag(key);
        if (old instanceof NBTTagDouble) tag.setDouble(key, value);
        else if (old instanceof NBTTagShort) tag.setShort(key, (short) Math.round(value));
        else tag.setInteger(key, (int) Math.round(value));
    }
}
