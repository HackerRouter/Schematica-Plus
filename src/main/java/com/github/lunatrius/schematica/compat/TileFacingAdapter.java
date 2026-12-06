// Facings that mod tile entities save in their NBT, turned with the schematic, by HackerRouter, 2026.
package com.github.lunatrius.schematica.compat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagByte;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagDouble;
import net.minecraft.nbt.NBTTagFloat;
import net.minecraft.nbt.NBTTagInt;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagShort;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import com.github.lunatrius.schematica.api.ISchematicVisualAdapter;
import com.github.lunatrius.schematica.util.SchematicTransform;
import com.github.lunatrius.schematica.world.schematic.BlockMetaTransform;

/**
 * Rotation and mirroring of directions mod tile entities keep in their saved NBT (GTNH 2.8.4 / 2.9.0 sources):
 * ForgeDirection ordinals or names, side-indexed arrays, per-side keys, 16-step rotations and offsets from the tile. The preview tile reads the turned NBT
 * back. Blocks handled here are not also turned through their Block.rotateBlock.
 */
final class TileFacingAdapter implements ISchematicVisualAdapter {
    enum Kind { ORDINAL, NAME, SIDE_KEYS, SIDE_ARRAY, MASK, HORIZONTAL, ROTATION16, OFFSET, ORDINAL_ARRAY, NAMED_SIDES, YAW, SIDE_TURN, HORIZONTAL1, ARC_LAMP, PANEL, NAME_KEYS, EXTENDED_INDEX, REDNET_LOGIC, INT3_OFFSET, MIRROR_TOGGLE, SHIELD_RELCOORDS, AGRICRAFT_MULTIBLOCK, AGRICRAFT_GRATE, MEKANISM_BASIC, CC_MONITOR, ROTATION8, CNPC_COUCH, CC_ORIENT, CAMO_META, LIST_ORDINAL }

    static final class Rule {
        final Kind kind;
        final String key;
        /** The operations the rule applies to; others leave the value alone (OpenComputers yaw/pitch). */
        final String operations;
        /** HORIZONTAL: the sides the low two bits 0-3 stand for; higher bits are kept. HORIZONTAL1: the sides of 1-4. */
        final ForgeDirection[] sides;
        Rule(Kind kind, String key, String operations) { this(kind, key, operations, HORIZONTAL_SIDES); }
        Rule(Kind kind, String key, String operations, ForgeDirection[] sides) { this.kind = kind; this.key = key; this.operations = operations; this.sides = sides; }
    }

    private static final Map<String, List<Rule>> RULES = new LinkedHashMap<>();
    private static final String ALL = "XYZxyz";
    private static final ForgeDirection[] HORIZONTAL_SIDES = {ForgeDirection.SOUTH, ForgeDirection.WEST, ForgeDirection.NORTH, ForgeDirection.EAST};

    static {
        add("ic2.core.block.TileEntityBlock", ordinal("facing"));
        // EnderIO
        add("crazypants.enderio.machine.AbstractMachineEntity", ordinal("facing"), sideKeys("face"));
        add("crazypants.enderio.machine.enchanter.TileEnchanter", ordinal("facing"));
        add("crazypants.enderio.machine.light.TileElectricLight", ordinal("face"));
        add("crazypants.enderio.machine.capbank.TileCapBank", sideKeys("face"), sideKeys("faceDisplay"));
        // Storage
        add("cpw.mods.ironchest.TileEntityIronChest", ordinal("facing"));
        add("com.jaquadro.minecraft.storagedrawers.block.tile.TileEntityDrawers", ordinal("Dir"));
        add("com.jaquadro.minecraft.storagedrawers.block.tile.TileEntityController", ordinal("Dir"));
        add("mcp.mobius.betterbarrels.common.blocks.TileEntityBarrel", ordinal("orientation"), ordinal("rotation"),
            sideArray("sideUpgrades"), sideArray("sideMeta"));
        add("com.dreammaster.modbabychest.TileEntityBabyChest", ordinal("facing"));
        add("com.brandon3055.draconicevolution.common.tileentities.TileDraconiumChest", ordinal("facing"));
        // Machines
        add("fox.spiteful.avaritia.tile.TileEntityCompressor", ordinal("Facing"));
        add("fox.spiteful.avaritia.tile.TileEntityNeutron", ordinal("Facing"));
        add("com.brandon3055.draconicevolution.common.tileentities.energynet.TileEnergyTransceiver", ordinal("Facing"));
        add("com.brandon3055.draconicevolution.common.tileentities.multiblocktiles.reactor.TileReactorStabilizer", ordinal("Facing"));
        add("com.brandon3055.draconicevolution.common.tileentities.multiblocktiles.reactor.TileReactorEnergyInjector", ordinal("Facing"));
        add("emt.tile.TileEntityEMT", ordinal("facing"));
        add("forestry.core.tiles.TileForestry", ordinal("Orientation"));
        add("lumien.randomthings.TileEntities.EnergyDistributors.TileEntityEnergyDistributor", ordinal("facing"));
        add("WayofTime.alchemicalWizardry.common.tileEntity.TEOrientable", ordinal("inputFace"), ordinal("outputFace"));
        // Nuclear Control (IC2 add-on with its own tiles)
        for (String tile : new String[] {"TileEntityHowlerAlarm", "TileEntityRangeTrigger", "TileEntityThermo",
            "TileEntityInfoPanelExtender", "TileEntityEnergyCounter", "TileEntityAverageCounter"}) {
            add("shedar.mods.ic2.nuclearcontrol.tileentities." + tile, ordinal("facing"));
        }
        // Nuclear Control panels: the screen's facing with its quarter turn on it (and the advanced panel's tilt)
        add("shedar.mods.ic2.nuclearcontrol.tileentities.TileEntityInfoPanel", new Rule(Kind.PANEL, "facing", ALL));
        // Railcraft
        String railcraft = "mods.railcraft.common.blocks.";
        for (String tile : new String[] {"machine.beta.TileEngine", "machine.alpha.TileTradeStation", "machine.alpha.TileSteamTrap",
            "machine.gamma.TileDispenserCart", "machine.gamma.TileItemUnloaderAdvanced", "machine.gamma.TileLoaderEnergyBase",
            "machine.gamma.TileItemLoaderAdvanced", "machine.gamma.TileRFLoaderBase", "detector.TileDetector"}) {
            add(railcraft + tile, ordinal("direction"));
        }
        for (String tile : new String[] {"machine.beta.TileChestRailcraft", "machine.alpha.TileSteamOven",
            "machine.epsilon.TileForceTrackEmitter", "aesthetics.post.TilePostEmblem"}) {
            add(railcraft + tile, ordinal("facing"));
        }
        add(railcraft + "signals.TileSignalBase", ordinal("Facing"));
        add(railcraft + "signals.TileSwitchBase", ordinal("Facing"));
        add(railcraft + "signals.TileBoxSequencer", ordinal("sideOutput"));
        // Tinkers' Construct
        for (String tile : new String[] {"smeltery.logic.SmelteryLogic", "smeltery.logic.FaucetLogic", "smeltery.logic.SmelteryDrainLogic",
            "tools.logic.FurnaceLogic"}) {
            add("tconstruct." + tile, ordinal("Direction"));
        }
        add("tconstruct.smeltery.logic.CastingBlockLogic", ordinal("direction"));
        // Tinkers' casting channels: open outputs, the side last filled from, the horizontal sub tanks by side name
        add("tconstruct.smeltery.logic.CastingChannelLogic", new Rule(Kind.ORDINAL_ARRAY, "validOutputs", ALL), ordinal("LastProvider"),
            new Rule(Kind.NAME_KEYS, "subTank_", ALL));
        add("tconstruct.tools.logic.CraftingStationLogic", ordinal("ChestDirection"));
        // BuildCraft engines and construction markers
        add("buildcraft.core.lib.engines.TileEngineBase", ordinal("orientation"));
        add("buildcraft.builders.TileConstructionMarker", ordinal("direction"));
        // Et Futurum Requiem shulker boxes, Natura netherrack furnace, Thaumic Tinkerer mobilizer, Computronics detector
        add("ganymedes01.etfuturum.tileentities.TileEntityShulkerBox", ordinal("Facing"));
        add("team.chisel.block.tileentity.TileEntityPresent", new Rule(Kind.HORIZONTAL, "rotation", ALL), ordinal("conDir"));
        add("ganymedes01.etfuturum.tileentities.TileEntityGlowLichen", new Rule(Kind.MASK, "State", ALL));
        add("mods.natura.blocks.tech.NetherrackFurnaceLogic", ordinal("Direction"));
        add("thaumic.tinkerer.common.block.tile.TileEntityMobilizer", ordinal("Direction"));
        add("thaumic.tinkerer.common.block.tile.TileRPlacer", ordinal("orientation"));
        add("thaumic.tinkerer.common.block.tile.transvector.TileTransvectorDislocator", ordinal("orientation"));
        add("pl.asie.computronics.integration.railcraft.tile.TileDigitalDetector", ordinal("direction"));
        // Witching Gadgets devices
        for (String tile : new String[] {"TileEntityBlastfurnace", "TileEntityCobbleGen", "TileEntityEssentiaPump", "TileEntityIceGen",
            "TileEntitySnowGen", "TileEntitySpinningWheel", "TileEntityCuttingTable", "TileEntityWallMirror", "TileEntityLabelLibrary"}) {
            add("witchinggadgets.common.blocks.tiles." + tile, ordinal("facing"));
        }
        // Tinkers' Mechworks
        for (String tile : new String[] {"DrawbridgeLogic", "AdvancedDrawbridgeLogic", "FirestarterLogic"}) {
            add("tmechworks.blocks.logic." + tile, ordinal("Direction"));
        }
        add("tmechworks.blocks.logic.SignalTerminalLogic", sideArray("sideChannel"), sideArray("receivingSides"), sideArray("connectedSides"));
        // EnderStorage chests and tanks: the yaw quarter (0 S, 1 W, 2 N, 3 E)
        add("codechicken.enderstorage.storage.item.TileEnderChest", new Rule(Kind.HORIZONTAL, "rot", ALL));
        add("codechicken.enderstorage.storage.liquid.TileEnderTank", new Rule(Kind.HORIZONTAL, "rot", ALL));
        // Galacticraft asteroids: the astro miner base faces ForgeDirection facing + 2, beam receivers any side
        add("micdoodle8.mods.galacticraft.planets.asteroids.tile.TileEntityMinerBase", new Rule(Kind.HORIZONTAL, "facing", ALL,
            new ForgeDirection[] {ForgeDirection.NORTH, ForgeDirection.SOUTH, ForgeDirection.WEST, ForgeDirection.EAST}));
        add("micdoodle8.mods.galacticraft.planets.asteroids.tile.TileEntityBeamReceiver", ordinal("FacingSide"));
        // Thaumcraft
        String tc = "thaumcraft.common.tiles.";
        for (String tile : new String[] {"TileAlembic", "TileBrainbox", "TileCentrifuge", "TileEldritchCrabSpawner", "TileEldritchLock",
            "TileFluxScrubber", "TileJarFillable", "TileThaumatorium"}) {
            add(tc + tile, ordinal("facing"));
        }
        add(tc + "TileEssentiaCrystalizer", ordinal("face"));
        add(tc + "TileEssentiaReservoir", ordinal("face"));
        for (String tile : new String[] {"TileCrystal", "TileVisRelay", "TileBellows", "TileArcaneLamp", "TileArcaneLampFertility",
            "TileArcaneLampGrowth", "TileArcaneBoreBase"}) {
            add(tc + tile, ordinal("orientation"));
        }
        add(tc + "TileArcaneBore", ordinal("orientation"), ordinal("baseOrientation"));
        add(tc + "TileTube", ordinal("side"), sideArray("open"));
        add(tc + "TileTubeBuffer", sideArray("open"), sideArray("choke"));
        add(tc + "TileBanner", new Rule(Kind.ROTATION16, "facing", ALL));
        // BiblioCraft: ((yaw quarter + 1) % 4), 0 E, 1 S, 2 W, 3 N; weapon cases add 4 when laid flat
        ForgeDirection[] biblio = {ForgeDirection.EAST, ForgeDirection.SOUTH, ForgeDirection.WEST, ForgeDirection.NORTH};
        String[][] angles = {{"Bookcase", "bookcaseAngle"}, {"GenericShelf", "genericShelfAngle"}, {"PotionShelf", "potionshelfAngle"},
            {"Label", "labelAngle"}, {"WeaponCase", "caseAngle"}, {"WeaponRack", "rackAngle"}, {"WritingDesk", "deskAngle"},
            {"DinnerPlate", "Angle"}, {"DiscRack", "Angle"}, {"MapFrame", "Angle"}, {"Seat", "Angle"}};
        for (String[] tile : angles) add("jds.bibliocraft.tileentities.TileEntity" + tile[0], new Rule(Kind.HORIZONTAL, tile[1], ALL, biblio));
        for (String tile : new String[] {"Clipboard", "Clock", "FancySign", "FancyWorkbench", "FramedChest", "FurniturePaneler", "Lamp",
            "Lantern", "PaintPress", "Painting", "SwordPedestal", "Typewriter"}) {
            add("jds.bibliocraft.tileentities.TileEntity" + tile, new Rule(Kind.HORIZONTAL, "angle", ALL, biblio));
        }
        // Witchery skulls on the floor: a 16-step rotation like vanilla skulls
        add("com.emoniph.witchery.blocks.BlockAlluringSkull$TileEntityAlluringSkull", new Rule(Kind.ROTATION16, "Rot", ALL));
        add("com.emoniph.witchery.blocks.BlockWolfHead$TileEntityWolfHead", new Rule(Kind.ROTATION16, "Rot", ALL));
        // Extra Utilities: generators keep (yaw quarter + 2) % 4, transfer nodes the pipe their search reached
        add("com.rwtema.extrautils.tileentity.generators.TileEntityGenerator", new Rule(Kind.HORIZONTAL, "rotation", ALL,
            new ForgeDirection[] {ForgeDirection.NORTH, ForgeDirection.EAST, ForgeDirection.SOUTH, ForgeDirection.WEST}));
        add("com.rwtema.extrautils.tileentity.transfernodes.TileEntityTransferNode", ordinal("pipe_dir"), new Rule(Kind.OFFSET, "pipe_", ALL));
        // Automagy: redcrystal face and power source side, its N/E/S/W connections; vis reader output sides (6 all)
        add("tuhljin.automagy.tiles.TileEntityRedcrystal", ordinal("orientation"), ordinal("powerSourceSide"), new Rule(Kind.NAMED_SIDES, "connect", ALL));
        add("tuhljin.automagy.tiles.TileEntityVisReader", new Rule(Kind.ORDINAL_ARRAY, "outputDir", ALL));
        // Malisis multi-block doors (rusty hatches, forcefield doors): the structure's direction
        for (String tile : new String[] {"core.tileentity.MultiBlockTileEntity", "doors.door.tileentity.RustyHatchTileEntity",
            "doors.door.tileentity.ForcefieldTileEntity"}) {
            add("net.malisis." + tile, ordinal("multiBlock/direction"));
        }
        // ArchitectureCraft shapes: the side their local bottom faces and a quarter turn around it, disconnected sides
        add("gcewing.architecture.common.tile.TileArchitecture", new Rule(Kind.SIDE_TURN, "side", ALL));
        add("gcewing.architecture.common.tile.TileShape", new Rule(Kind.MASK, "Disconnected", ALL));
        // Galacticraft arc lamps: the lit side as 0-3 relative to the side the lamp sits on (the block metadata)
        add("micdoodle8.mods.galacticraft.core.tile.TileEntityArclamp", new Rule(Kind.ARC_LAMP, "Facing", ALL));
        // Blood Magic master ritual stones (and Blood Arsenal's): the ritual's direction, 1 N 2 E 3 S 4 W
        add("WayofTime.alchemicalWizardry.common.tileEntity.TEMasterStone", new Rule(Kind.HORIZONTAL1, "direction", ALL,
            new ForgeDirection[] {ForgeDirection.NORTH, ForgeDirection.EAST, ForgeDirection.SOUTH, ForgeDirection.WEST}));
        // Draconic gates, Thaumic Horizons node monitors/amplifiers/stabilizers, Ender IO reservoirs, Loot Games,
        // Gadomancy sticky jars (and the jar inside), Botanic Horizons automation blocks (N, E, S, W)
        add("com.brandon3055.draconicevolution.common.tileentities.gates.TileGate", ordinal("Output"));
        add("com.kentington.thaumichorizons.common.tiles.TileNodeMonitor", ordinal("dir"));
        add("com.kentington.thaumichorizons.common.tiles.TileTransductionAmplifier", ordinal("dir"));
        add("com.kentington.thaumichorizons.common.tiles.TileVortexStabilizer", ordinal("direction"));
        add("crazypants.enderio.machine.reservoir.TileReservoir", ordinal("front"), ordinal("up"), ordinal("right"));
        add("eu.usrv.legacylootgames.gol.tiles.LegacyGameOfLightTile", ordinal("mTEDirection"));
        add("makeo.gadomancy.common.blocks.tiles.TileStickyJar", ordinal("placedOn"), ordinal("parent/facing"));
        add("net.fuzzycraft.botanichorizons.addons.tileentity.AutomationTileEntity", new Rule(Kind.HORIZONTAL, "face", ALL,
            new ForgeDirection[] {ForgeDirection.NORTH, ForgeDirection.EAST, ForgeDirection.SOUTH, ForgeDirection.WEST}));
        // Thaumic Energistics providers (6 none), Mechworks signal bus placed sides, Steve's Factory Manager breaker placing side
        add("thaumicenergistics.common.tiles.abstraction.TileProviderBase", ordinal("TEAttachSide"));
        add("thaumicenergistics.common.tiles.TileGearBox", new Rule(Kind.MASK, "crankables", ALL));
        add("tmechworks.blocks.logic.SignalBusLogic", new Rule(Kind.MASK, "placedSides", ALL));
        add("vswe.stevesfactory.blocks.TileEntityBreaker", ordinal("Direction"));
        // FloodLights
        add("de.keridos.floodlights.tileentity.TileEntityFL", ordinal("teDirection"));
        // Draconic teleporter stands: the placer's head yaw in degrees
        add("com.brandon3055.draconicevolution.common.tileentities.TileTeleporterStand", new Rule(Kind.YAW, "Rotation", ALL));
        // OpenComputers: yaw is horizontal, pitch UP, DOWN or NORTH (level); tilting is not representable
        add("com.gtnewhorizons.galaxia.registry.block.GalaxiaMultiblockBase", new Rule(Kind.EXTENDED_INDEX, "facing", ALL), ordinal("placedFacing"));
        add("li.cil.oc.common.tileentity.traits.Rotatable", new Rule(Kind.ORDINAL, "oc:yaw", "Yxz"), new Rule(Kind.ORDINAL, "oc:pitch", "y"));
        add("weightingscales.TEScale", new Rule(Kind.HORIZONTAL, "direction", ALL, biblio));
        add("at.flabs.betterfurnaces.core.TileEntityBetterFurnace", ordinal("face"));
        add("com.draco18s.artifacts.entity.TileEntityDisplayPedestal", new Rule(Kind.YAW, "rotation", ALL));
        add("com.stek101.projectzulu.common.blocks.heads.TileEntityMobHeads", new Rule(Kind.ROTATION16, "Rot", ALL));
        add("gcewing.prospecting.BaseTileEntity", new Rule(Kind.SIDE_TURN, "side", ALL));
        add("extracells.tileentity.TileEntityFluidInterface", sideKeys("tank#"), sideKeys("filter#"));
        add("cofh.thermalexpansion.block.TileReconfigurable", ordinal("Facing"), sideArray("SideCache"));
        add("cofh.thermalexpansion.block.dynamo.TileDynamoBase", ordinal("Facing"));
        add("cofh.thermalexpansion.block.cache.TileCache", ordinal("Facing"));
        add("cofh.thermalexpansion.block.strongbox.TileStrongbox", ordinal("Facing"));
        add("cofh.thermaldynamics.block.TileTDBase", sideKeys("attachment"), sideKeys("facade"), sideKeys("conTypes"));
        add("powercrystals.minefactoryreloaded.tile.base.TileEntityFactory", ordinal("rotation"));
        add("powercrystals.minefactoryreloaded.tile.rednet.TileEntityRedNetCable", sideArray("sideSubnets"), sideArray("cableMode"));
        add("powercrystals.minefactoryreloaded.tile.rednet.TileEntityRedNetEnergy", sideArray("SideMode"));
        add("powercrystals.minefactoryreloaded.tile.transport.TileEntityPlasticPipe", sideArray("SideMode"));
        add("powercrystals.minefactoryreloaded.tile.rednet.TileEntityRedNetLogic", new Rule(Kind.REDNET_LOGIC, "circuits", ALL));
        add("erogenousbeef.bigreactors.common.tileentity.base.TileEntityBeefBase", ordinal("facing"));
        add("blusunrize.immersiveengineering.common.blocks.TileEntityIEBase", ordinal("facing"), sideArray("sideConfig"), sideArray("sockets"), sideArray("sideFilter"));
        add("blusunrize.immersiveengineering.common.blocks.metal.TileEntityMultiblockPart",
            new Rule(Kind.INT3_OFFSET, "offset", ALL), new Rule(Kind.MIRROR_TOGGLE, "mirrored", "xz"));
        add("blusunrize.immersiveengineering.common.blocks.metal.TileEntityTransformer", new Rule(Kind.ORDINAL, "postAttached", "Yxz"));
        add("blusunrize.immersiveengineering.common.blocks.metal.TileEntityFloodlight", ordinal("side"));
        add("mcjty.rftools.blocks.shield.ShieldTEBase", new Rule(Kind.SHIELD_RELCOORDS, "relcoords", ALL));
        add("com.InfinityRaider.AgriCraft.tileentity.TileEntityAgricraft", ordinal("direction"));
        add("com.InfinityRaider.AgriCraft.tileentity.irrigation.TileEntityTank", new Rule(Kind.AGRICRAFT_MULTIBLOCK, "agricraft_MultiBlock", ALL));
        add("com.InfinityRaider.AgriCraft.tileentity.decoration.TileEntityGrate", new Rule(Kind.AGRICRAFT_GRATE, "ac_Flag", ALL));
        add("mekanism.common.tile.TileEntityBasicBlock", new Rule(Kind.MEKANISM_BASIC, "facing", ALL));
        add("dan200.computercraft.shared.peripheral.common.TilePeripheralBase", ordinal("dir"));
        add("dan200.computercraft.shared.turtle.blocks.TileTurtle", ordinal("dir"));
        add("dan200.computercraft.shared.peripheral.monitor.TileMonitor", new Rule(Kind.CC_MONITOR, "xIndex", "Yxyz"));
        add("noppes.npcs.blocks.tiles.TileBigSign", new Rule(Kind.HORIZONTAL, "SignRotation", "Yxz"));
        add("noppes.npcs.blocks.tiles.TileBorder", new Rule(Kind.HORIZONTAL, "BorderRotation", "Yxz"));
        add("noppes.npcs.blocks.tiles.TileCouchWood", new Rule(Kind.CNPC_COUCH, "CouchLeft", "xz"));
        add("noppes.npcs.blocks.tiles.TileCouchWool", new Rule(Kind.CNPC_COUCH, "CouchLeft", "xz"));
        add("org.dave.CompactMachines.tileentity.TileEntityInterface", ordinal("side"));
        add("sync.common.tileentity.TileEntityDualVertical", new Rule(Kind.HORIZONTAL, "face", "Yxz"));
        add("sync.common.tileentity.TileEntityTreadmill", new Rule(Kind.HORIZONTAL, "face", "Yxz"));
        add("com.rwtema.funkylocomotion.blocks.TileSlider", ordinal("SlideDirection"));
        add("mrtjp.mcframes.TileMotor", new Rule(Kind.CC_ORIENT, "orient", ALL));
        add("mrtjp.projectred.expansion.TileMachine", new Rule(Kind.CC_ORIENT, "rot", ALL));
        add("com.hbm.tileentity.network.TileEntityCraneBase", ordinal("CraneOutputOverride"));
        add("com.bioxx.tfc.TileEntities.TEBarrel", new Rule(Kind.HORIZONTAL, "rotation", "Yxz"));
        add("com.bioxx.tfc.TileEntities.TELoom", new Rule(Kind.HORIZONTAL, "rotation", "Yxz"));
        add("com.bioxx.tfc.TileEntities.TEFenceGate", new Rule(Kind.HORIZONTAL, "dir", "Yxz"));
        add("com.bioxx.tfc.TileEntities.TEStand", new Rule(Kind.YAW, "yaw", ALL));
        add("matteroverdrive.tile.TileEntityBoundingBox", ordinal("bp_dir"));
        add("matteroverdrive.tile.pipes.TileEntityPipe", new Rule(Kind.MASK, "Connections", ALL));
        add("com.github.abrarsyed.secretroomsmod.blocks.TileEntityCamo", sideKeys("isCamo"));
        add("thaumic.tinkerer.common.block.tile.TileCamo", new Rule(Kind.CAMO_META, "camo:camoMeta", ALL));
        add("com.mrcrayfish.furniture.tileentity.TileEntityPlate", new Rule(Kind.HORIZONTAL, "Rotation", "Yxz"));
        add("portalgun.common.tileentity.TileEntityPortalMod", ordinal("sideOn"), ordinal("spSideOn"));
        add("portalgun.common.tileentity.TileEntityAFP", ordinal("sideOn"));
        add("portalgun.common.tileentity.TileEntityHEP", ordinal("sideOn"));
        add("moze_intel.projecte.gameObjs.tiles.TileEmcDirection", ordinal("Direction"));
        add("com.xcompwiz.mystcraft.tileentity.ITileEntityRotateable", new Rule(Kind.YAW, "Yaw", "Yxz"));
        add("io.endertech.tile.TileET", ordinal("orientation"));
        add("vswe.stevesfactory.blocks.TileEntityCamouflage", sideArray("Sides"));
        add("vswe.stevescarts.TileEntities.TileEntityDistributor", new Rule(Kind.SIDE_KEYS, "Side", ALL,
            new ForgeDirection[] {ForgeDirection.UP, ForgeDirection.DOWN, ForgeDirection.NORTH, ForgeDirection.WEST, ForgeDirection.SOUTH, ForgeDirection.EAST}));
        add("dan200.qcraft.shared.TileEntityQBlock", sideKeys("s"), sideKeys("c"), ordinal("d"), ordinal("c"));
        add("com.cout970.magneticraft.tileentity.multiblock.TileMB_Base", ordinal("Dire"));
        add("ua.pp.shurgent.tfctech.tileentities.TEInductionSmelter", new Rule(Kind.HORIZONTAL, "rotation", "Yxz"));
        add("ua.pp.shurgent.tfctech.tileentities.TELatexExtractor", new Rule(Kind.HORIZONTAL, "rotation", "Yxz"));
        add("ua.pp.shurgent.tfctech.tileentities.TEModuleBase", sideArray("sideConfig"));
        add("unwrittenfun.minecraft.immersiveintegration.tiles.TileIndustrialCokeOven", new Rule(Kind.INT3_OFFSET, "offset", ALL));
        add("unwrittenfun.minecraft.immersiveintegration.tiles.TileItemRobin", sideArray("sideCount"), ordinal("currentSide"),
            new Rule(Kind.LIST_ORDINAL, "items:side", ALL));
        add("unwrittenfun.minecraft.immersiveintegration.tiles.TileWallConnector", new Rule(Kind.LIST_ORDINAL, "SideStacks:Side", ALL));
        add("com.mia.props.common.TileProps", new Rule(Kind.ROTATION16, "BlockRotation", ALL));
    }

    private static Rule ordinal(String key) { return new Rule(Kind.ORDINAL, key, ALL); }
    private static Rule sideKeys(String prefix) { return new Rule(Kind.SIDE_KEYS, prefix, ALL); }
    private static Rule sideArray(String key) { return new Rule(Kind.SIDE_ARRAY, key, ALL); }

    private static void add(String type, Rule... rules) {
        List<Rule> list = new ArrayList<>();
        for (Rule rule : rules) list.add(rule);
        RULES.put(type, list);
    }

    private static List<Rule> rules(Object tile) {
        List<Rule> result = new ArrayList<>();
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (Map.Entry<String, List<Rule>> entry : RULES.entrySet()) {
            if (!Reflect.is(tile, entry.getKey())) continue;
            for (Rule rule : entry.getValue()) {
                if (seen.add(rule.kind.name() + ':' + rule.key)) result.add(rule);
            }
        }
        if (Reflect.is(tile, "noppes.npcs.blocks.tiles.TileColorable")) {
            boolean eightWay = Reflect.is(tile, "noppes.npcs.blocks.tiles.TileBarrel")
                || Reflect.is(tile, "noppes.npcs.blocks.tiles.TileCampfire")
                || Reflect.is(tile, "noppes.npcs.blocks.tiles.TileCandle")
                || Reflect.is(tile, "noppes.npcs.blocks.tiles.TileLamp");
            Rule rule = new Rule(eightWay ? Kind.ROTATION8 : Kind.HORIZONTAL, "BannerRotation", "Yxz");
            if (seen.add(rule.kind.name() + ':' + rule.key)) result.add(rule);
        }
        return result;
    }

    @Override public String id() { return "plus:tile_facings"; }
    @Override public boolean supports(TileEntity tile) { return !rules(tile).isEmpty(); }
    @Override public NBTTagCompound capture(TileEntity tile) { return null; }
    @Override public void restore(TileEntity tile, NBTTagCompound data) {}
    @Override public boolean replacesDescriptionPacket(TileEntity tile) { return false; }
    @Override public boolean transformsNBT(TileEntity tile) { return true; }

    @Override public void transformNBT(TileEntity tile, NBTTagCompound data, char operation) {
        apply(rules(tile), data, operation, metadata(tile));
    }

    @Override public void transformPreview(TileEntity tile, char operation) {
        NBTTagCompound data = new NBTTagCompound();
        tile.writeToNBT(data);
        apply(rules(tile), data, operation, metadata(tile));
        tile.readFromNBT(data);
    }

    /** The metadata of the tile's block, already turned with the schematic (SchematicWorld sets it); -1 if unknown. */
    private static int metadata(TileEntity tile) {
        if (tile.blockMetadata >= 0) return tile.blockMetadata;
        try {
            return tile.getWorldObj() == null ? -1 : tile.getWorldObj().getBlockMetadata(tile.xCoord, tile.yCoord, tile.zCoord);
        } catch (RuntimeException e) {
            return -1;
        }
    }

    static void apply(List<Rule> rules, NBTTagCompound root, char operation) { apply(rules, root, operation, -1); }

    static void apply(List<Rule> rules, NBTTagCompound root, char operation, int metadata) {
        for (Rule rule : rules) {
            if (rule.operations.indexOf(operation) < 0) continue;
            // "compound/key" for a key inside a compound
            NBTTagCompound data = root;
            String key = rule.key;
            int slash = key.lastIndexOf('/');
            if (slash >= 0) {
                if (!root.hasKey(key.substring(0, slash), 10)) continue;
                data = root.getCompoundTag(key.substring(0, slash));
                key = key.substring(slash + 1);
            }
            switch (rule.kind) {
                case ORDINAL: {
                    NBTBase tag = data.getTag(key);
                    if (!(tag instanceof NBTBase.NBTPrimitive)) break;
                    int value = ((NBTBase.NBTPrimitive) tag).func_150287_d();
                    if (value < 0 || value > 5) break;
                    int turned = SchematicTransform.direction(operation, ForgeDirection.getOrientation(value)).ordinal();
                    data.setTag(key, tag instanceof NBTTagByte ? new NBTTagByte((byte) turned)
                        : tag instanceof NBTTagShort ? new NBTTagShort((short) turned) : new NBTTagInt(turned));
                    break;
                }
                case EXTENDED_INDEX: {
                    if (!data.hasKey(key, 99)) break;
                    try {
                        Integer turned = StructureLibFacing.transformIndex(data.getInteger(key), operation, false, true);
                        if (turned != null) data.setInteger(key, turned);
                    } catch (ReflectiveOperationException | RuntimeException ignored) {}
                    break;
                }
                case NAME:
                    if (!data.hasKey(key, 8)) break;
                    try {
                        ForgeDirection side = ForgeDirection.valueOf(data.getString(key));
                        if (side != ForgeDirection.UNKNOWN) data.setString(key, SchematicTransform.direction(operation, side).name());
                    } catch (IllegalArgumentException ignored) {}
                    break;
                case SIDE_KEYS: {
                    Map<String, NBTBase> moved = new LinkedHashMap<>();
                    ForgeDirection[] order = rule.sides.length == 6 ? rule.sides : ForgeDirection.VALID_DIRECTIONS;
                    for (int i = 0; i < order.length; i++) {
                        String sideKey = key + i;
                        if (!data.hasKey(sideKey)) continue;
                        ForgeDirection turned = SchematicTransform.direction(operation, order[i]);
                        int index = Arrays.asList(order).indexOf(turned);
                        if (index >= 0) {
                            moved.put(key + index, data.getTag(sideKey));
                            data.removeTag(sideKey);
                        }
                    }
                    for (Map.Entry<String, NBTBase> entry : moved.entrySet()) data.setTag(entry.getKey(), entry.getValue());
                    break;
                }
                case SIDE_ARRAY:
                    if (data.hasKey(key, 11) && (data.getIntArray(key).length == 6 || data.getIntArray(key).length == 7)) {
                        int[] values = data.getIntArray(key).clone();
                        int[] sides = Arrays.copyOf(values, 6);
                        SchematicTransform.sides(operation, sides);
                        System.arraycopy(sides, 0, values, 0, 6);
                        data.setIntArray(key, values);
                    } else if (data.hasKey(key, 7) && (data.getByteArray(key).length == 6 || data.getByteArray(key).length == 7)) {
                        byte[] values = data.getByteArray(key).clone();
                        byte[] sides = Arrays.copyOf(values, 6);
                        SchematicTransform.sides(operation, sides);
                        System.arraycopy(sides, 0, values, 0, 6);
                        data.setByteArray(key, values);
                    } else if (data.hasKey(key, 9) && data.getTagList(key, 10).tagCount() == 6) {
                        NBTTagList list = data.getTagList(key, 10);
                        NBTTagCompound[] entries = new NBTTagCompound[6];
                        for (int i = 0; i < 6; i++) entries[i] = (NBTTagCompound) list.getCompoundTagAt(i).copy();
                        SchematicTransform.sides(operation, entries);
                        NBTTagList rotated = new NBTTagList();
                        for (NBTTagCompound entry : entries) rotated.appendTag(entry);
                        data.setTag(key, rotated);
                    }
                    break;
                case HORIZONTAL: {
                    NBTBase tag = data.getTag(key);
                    if (!(tag instanceof NBTBase.NBTPrimitive)) break;
                    int raw = ((NBTBase.NBTPrimitive) tag).func_150287_d();
                    ForgeDirection turned = SchematicTransform.direction(operation, rule.sides[raw & 3]);
                    int index = Arrays.asList(rule.sides).indexOf(turned);
                    if (index < 0) break;
                    index |= raw & ~3;
                    data.setTag(key, tag instanceof NBTTagByte ? new NBTTagByte((byte) index)
                        : tag instanceof NBTTagShort ? new NBTTagShort((short) index) : new NBTTagInt(index));
                    break;
                }
                case ROTATION16: {
                    NBTBase tag = data.getTag(key);
                    if (!(tag instanceof NBTBase.NBTPrimitive)) break;
                    int rotation = BlockMetaTransform.rotation16(((NBTBase.NBTPrimitive) tag).func_150287_d() & 15, operation);
                    data.setTag(key, tag instanceof NBTTagByte ? new NBTTagByte((byte) rotation)
                        : tag instanceof NBTTagShort ? new NBTTagShort((short) rotation) : new NBTTagInt(rotation));
                    break;
                }
                case OFFSET: {
                    String x = key + "x", y = key + "y", z = key + "z";
                    if (!data.hasKey(x) && !data.hasKey(y) && !data.hasKey(z)) break;
                    double[] moved = SchematicTransform.point(operation, data.getInteger(x), data.getInteger(y), data.getInteger(z), 0, 0, 0);
                    data.setInteger(x, (int) Math.round(moved[0]));
                    data.setInteger(y, (int) Math.round(moved[1]));
                    data.setInteger(z, (int) Math.round(moved[2]));
                    break;
                }
                case ORDINAL_ARRAY:
                    if (data.hasKey(key, 11)) {
                        int[] values = data.getIntArray(key).clone();
                        for (int i = 0; i < values.length; i++) {
                            if (values[i] >= 0 && values[i] <= 5) values[i] = SchematicTransform.direction(operation, ForgeDirection.getOrientation(values[i])).ordinal();
                        }
                        data.setIntArray(key, values);
                    }
                    break;
                case NAMED_SIDES: {
                    Map<String, NBTBase> moved = new LinkedHashMap<>();
                    for (ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
                        String sideKey = key + side.name().charAt(0);
                        if (side.offsetY != 0 || !data.hasKey(sideKey)) continue;
                        ForgeDirection turned = SchematicTransform.direction(operation, side);
                        if (turned.offsetY != 0) { moved.clear(); break; }
                        moved.put(key + turned.name().charAt(0), data.getTag(sideKey));
                    }
                    if (moved.isEmpty()) break;
                    for (ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) if (side.offsetY == 0) data.removeTag(key + side.name().charAt(0));
                    for (Map.Entry<String, NBTBase> entry : moved.entrySet()) data.setTag(entry.getKey(), entry.getValue());
                    break;
                }
                case HORIZONTAL1: {
                    NBTBase tag = data.getTag(key);
                    if (!(tag instanceof NBTBase.NBTPrimitive)) break;
                    int value = ((NBTBase.NBTPrimitive) tag).func_150287_d();
                    if (value < 1 || value > 4) break;
                    int index = Arrays.asList(rule.sides).indexOf(SchematicTransform.direction(operation, rule.sides[value - 1]));
                    if (index >= 0) data.setInteger(key, index + 1);
                    break;
                }
                case SIDE_TURN: {
                    int shape = data.hasKey("Shape") ? data.getInteger("Shape") : -1;
                    int[] turned = SideTurn.apply(data.getByte(key), data.getByte("turn"), shape, operation);
                    if (turned == null) break;
                    data.setByte(key, (byte) turned[0]);
                    data.setByte("turn", (byte) turned[1]);
                    if (turned[2] != shape) data.setInteger("Shape", turned[2]);
                    if (Character.isLowerCase(operation) && data.getByte("offsetX") != 0) data.setByte("offsetX", (byte) -data.getByte("offsetX"));
                    break;
                }
                case NAME_KEYS: {
                    // keys "prefix" + ForgeDirection name; only sides that already have a key can take one
                    Map<String, NBTBase> moved = new LinkedHashMap<>();
                    for (ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
                        if (!data.hasKey(key + side.name())) continue;
                        ForgeDirection turned = SchematicTransform.direction(operation, side);
                        if (!data.hasKey(key + turned.name())) { moved.clear(); break; }
                        moved.put(key + turned.name(), data.getTag(key + side.name()));
                    }
                    for (Map.Entry<String, NBTBase> entry : moved.entrySet()) data.setTag(entry.getKey(), entry.getValue());
                    break;
                }
                case ARC_LAMP: {
                    if (!data.hasKey(key) || metadata < 0 || metadata > 5) break;
                    int turned = arcLamp(metadata, data.getInteger(key), operation);
                    if (turned >= 0) data.setInteger(key, turned);
                    break;
                }
                case PANEL: {
                    NBTBase tag = data.getTag(key);
                    if (!(tag instanceof NBTBase.NBTPrimitive)) break;
                    int facing = ((NBTBase.NBTPrimitive) tag).func_150287_d();
                    if (facing < 0 || facing > 5) break;
                    int[] turned = panel(facing, data.getInteger("rotation"), operation);
                    if (turned == null) break;
                    data.setTag(key, tag instanceof NBTTagByte ? new NBTTagByte((byte) turned[0])
                        : tag instanceof NBTTagShort ? new NBTTagShort((short) turned[0]) : new NBTTagInt(turned[0]));
                    data.setInteger("rotation", turned[1]);
                    if (Character.isLowerCase(operation) && data.hasKey("rotateHor")) data.setByte("rotateHor", (byte) -data.getByte("rotateHor"));
                    break;
                }
                case YAW: {
                    NBTBase tag = data.getTag(key);
                    if (!(tag instanceof NBTBase.NBTPrimitive)) break;
                    double yaw = ((NBTBase.NBTPrimitive) tag).func_150286_g();
                    double turned = operation == 'Y' ? yaw + 90 : operation == 'x' ? -yaw : operation == 'z' ? 180 - yaw : yaw;
                    turned = ((turned % 360) + 360) % 360;
                    if (tag instanceof NBTTagFloat) data.setFloat(key, (float) turned);
                    else if (tag instanceof NBTTagDouble) data.setDouble(key, turned);
                    else if (tag instanceof NBTTagShort) data.setShort(key, (short) Math.round(turned));
                    else data.setInteger(key, (int) Math.round(turned));
                    break;
                }
                case MASK: {
                    NBTBase tag = data.getTag(key);
                    if (!(tag instanceof NBTBase.NBTPrimitive)) break;
                    int mask = SchematicTransform.sideMask(operation, ((NBTBase.NBTPrimitive) tag).func_150287_d());
                    data.setTag(key, tag instanceof NBTTagByte ? new NBTTagByte((byte) mask)
                        : tag instanceof NBTTagShort ? new NBTTagShort((short) mask) : new NBTTagInt(mask));
                    break;
                }
                case REDNET_LOGIC: {
                    if (!data.hasKey(key, 9)) break;
                    NBTTagList circuits = data.getTagList(key, 10);
                    for (int i = 0; i < circuits.tagCount(); i++) {
                        NBTTagCompound circuit = circuits.getCompoundTagAt(i);
                        transformRedNetPins(circuit, "inputPins", operation);
                        transformRedNetPins(circuit, "outputPins", operation);
                    }
                    break;
                }
                case INT3_OFFSET: {
                    if (!data.hasKey(key, 11)) break;
                    int[] offset = data.getIntArray(key);
                    if (offset.length != 3) break;
                    double[] moved = SchematicTransform.point(operation, offset[0], offset[1], offset[2], 0, 0, 0);
                    data.setIntArray(key, new int[] {(int) Math.round(moved[0]), (int) Math.round(moved[1]), (int) Math.round(moved[2])});
                    break;
                }
                case MIRROR_TOGGLE: {
                    if (data.hasKey(key, 1)) data.setBoolean(key, !data.getBoolean(key));
                    break;
                }
                case SHIELD_RELCOORDS: {
                    if (!data.hasKey(key, 7)) break;
                    byte[] raw = data.getByteArray(key);
                    if (raw.length < 6 || raw.length % 6 != 0) break;
                    byte[] out = new byte[raw.length];
                    for (int i = 0; i < raw.length; i += 6) {
                        short dx = (short) (((raw[i] & 0xff) << 8) | (raw[i + 1] & 0xff));
                        short dy = (short) (((raw[i + 2] & 0xff) << 8) | (raw[i + 3] & 0xff));
                        short dz = (short) (((raw[i + 4] & 0xff) << 8) | (raw[i + 5] & 0xff));
                        double[] moved = SchematicTransform.point(operation, dx, dy, dz, 0, 0, 0);
                        short ndx = (short) Math.round(moved[0]);
                        short ndy = (short) Math.round(moved[1]);
                        short ndz = (short) Math.round(moved[2]);
                        out[i] = (byte) ((ndx >> 8) & 0xff);
                        out[i + 1] = (byte) (ndx & 0xff);
                        out[i + 2] = (byte) ((ndy >> 8) & 0xff);
                        out[i + 3] = (byte) (ndy & 0xff);
                        out[i + 4] = (byte) ((ndz >> 8) & 0xff);
                        out[i + 5] = (byte) (ndz & 0xff);
                    }
                    data.setByteArray(key, out);
                    break;
                }
                case AGRICRAFT_MULTIBLOCK: {
                    if (!data.hasKey(key, 10)) break;
                    NBTTagCompound mb = data.getCompoundTag(key);
                    int sx = mb.getInteger("agricraftX2"), sy = mb.getInteger("agricraftY2"), sz = mb.getInteger("agricraftZ2");
                    if (sx <= 0 || sy <= 0 || sz <= 0) break;
                    int px = mb.getInteger("agricraftX"), py = mb.getInteger("agricraftY"), pz = mb.getInteger("agricraftZ");
                    double[] moved = SchematicTransform.point(operation, px, py, pz, sx - 1, sy - 1, sz - 1);
                    mb.setInteger("agricraftX", (int) Math.round(moved[0]));
                    mb.setInteger("agricraftY", (int) Math.round(moved[1]));
                    mb.setInteger("agricraftZ", (int) Math.round(moved[2]));
                    int nsx = operation == 'Y' ? sz : operation == 'Z' ? sy : sx;
                    int nsy = operation == 'X' ? sz : operation == 'Z' ? sx : sy;
                    int nsz = operation == 'Y' ? sx : operation == 'X' ? sy : sz;
                    mb.setInteger("agricraftX2", nsx);
                    mb.setInteger("agricraftY2", nsy);
                    mb.setInteger("agricraftZ2", nsz);
                    break;
                }
                case AGRICRAFT_GRATE: {
                    if (!data.hasKey(key, 99)) break;
                    int orient = data.getShort(key);
                    if (orient < 0 || orient > 2) break;
                    ForgeDirection normal = orient == 0 ? ForgeDirection.SOUTH : orient == 1 ? ForgeDirection.EAST : ForgeDirection.UP;
                    ForgeDirection turned = SchematicTransform.direction(operation, normal);
                    int newOrient = turned == ForgeDirection.NORTH || turned == ForgeDirection.SOUTH ? 0
                        : turned == ForgeDirection.WEST || turned == ForgeDirection.EAST ? 1 : 2;
                    boolean flipped = turned == ForgeDirection.NORTH || turned == ForgeDirection.WEST || turned == ForgeDirection.DOWN;
                    data.setShort(key, (short) newOrient);
                    if (flipped) {
                        if (data.hasKey("meta", 99)) {
                            int offset = data.getShort("meta");
                            if (offset >= 0 && offset <= 2) data.setShort("meta", (short) (2 - offset));
                        }
                        if (data.hasKey("weed", 99)) {
                            int vines = data.getShort("weed");
                            if (vines == 1 || vines == 2) data.setShort("weed", (short) (3 - vines));
                        }
                    }
                    break;
                }
                case MEKANISM_BASIC: {
                    NBTBase tag = data.getTag(key);
                    if (!(tag instanceof NBTBase.NBTPrimitive)) break;
                    int oldFacing = ((NBTBase.NBTPrimitive) tag).func_150287_d();
                    if (oldFacing < 0 || oldFacing > 5) break;
                    int newFacing = SchematicTransform.direction(operation, ForgeDirection.getOrientation(oldFacing)).ordinal();
                    if (data.getBoolean("sideDataStored")) {
                        for (Object rawKey : new ArrayList<>(data.func_150296_c())) {
                            if (!(rawKey instanceof String)) continue;
                            String configKey = (String) rawKey;
                            if (!configKey.startsWith("config") || !data.hasKey(configKey, 7)) continue;
                            byte[] oldConfig = data.getByteArray(configKey);
                            if (oldConfig.length != 6) continue;
                            byte[] newConfig = new byte[6];
                            for (int side = 0; side < 6; side++) {
                                int oldBase = mekanismBaseOrientation(side, oldFacing);
                                int turnedSide = SchematicTransform.direction(operation, ForgeDirection.getOrientation(side)).ordinal();
                                int newBase = mekanismBaseOrientation(turnedSide, newFacing);
                                newConfig[newBase] = oldConfig[oldBase];
                            }
                            data.setByteArray(configKey, newConfig);
                        }
                    }
                    data.setTag(key, tag instanceof NBTTagByte ? new NBTTagByte((byte) newFacing)
                        : tag instanceof NBTTagShort ? new NBTTagShort((short) newFacing) : new NBTTagInt(newFacing));
                    break;
                }
                case CC_MONITOR: {
                    if (data.hasKey("dir", 99)) {
                        int dir = data.getInteger("dir");
                        int band = dir / 6;
                        int side = dir % 6;
                        if ((band == 1 || band == 2) && side >= 2 && side <= 5) {
                            if (operation == 'y') {
                                data.setInteger("dir", (3 - band) * 6 + side);
                            } else if (operation == 'Y' || operation == 'x' || operation == 'z') {
                                int turned = SchematicTransform.direction(operation, ForgeDirection.getOrientation(side)).ordinal();
                                data.setInteger("dir", band * 6 + turned);
                            }
                        }
                    }
                    if (operation == 'x' || operation == 'z') {
                        int w = data.getInteger("width");
                        if (w > 1 && data.hasKey("xIndex", 99)) data.setInteger("xIndex", w - 1 - data.getInteger("xIndex"));
                    } else if (operation == 'y') {
                        int h = data.getInteger("height");
                        if (h > 1 && data.hasKey("yIndex", 99)) data.setInteger("yIndex", h - 1 - data.getInteger("yIndex"));
                    }
                    break;
                }
                case ROTATION8: {
                    NBTBase tag = data.getTag(key);
                    if (!(tag instanceof NBTBase.NBTPrimitive)) break;
                    int rotation = BlockMetaTransform.rotation16((((NBTBase.NBTPrimitive) tag).func_150287_d() & 7) * 2, operation) >> 1;
                    data.setTag(key, tag instanceof NBTTagByte ? new NBTTagByte((byte) rotation)
                        : tag instanceof NBTTagShort ? new NBTTagShort((short) rotation) : new NBTTagInt(rotation));
                    break;
                }
                case CNPC_COUCH: {
                    if (data.hasKey("CouchLeft") || data.hasKey("CouchRight")) {
                        boolean left = data.getBoolean("CouchLeft");
                        boolean right = data.getBoolean("CouchRight");
                        data.setBoolean("CouchLeft", right);
                        data.setBoolean("CouchRight", left);
                    }
                    if (data.hasKey("CouchCornerLeft") || data.hasKey("CouchCornerRight")) {
                        boolean cornerLeft = data.getBoolean("CouchCornerLeft");
                        boolean cornerRight = data.getBoolean("CouchCornerRight");
                        data.setBoolean("CouchCornerLeft", cornerRight);
                        data.setBoolean("CouchCornerRight", cornerLeft);
                    }
                    break;
                }
                case CC_ORIENT: {
                    NBTBase tag = data.getTag(key);
                    if (!(tag instanceof NBTBase.NBTPrimitive)) break;
                    int orient = MultipartTransforms.orientation(((NBTBase.NBTPrimitive) tag).func_150287_d() & 255, operation);
                    data.setTag(key, tag instanceof NBTTagByte ? new NBTTagByte((byte) orient)
                        : tag instanceof NBTTagShort ? new NBTTagShort((short) orient) : new NBTTagInt(orient));
                    break;
                }
                case CAMO_META: {
                    int colon = key.indexOf(':');
                    if (colon <= 0 || colon >= key.length() - 1) break;
                    String blockKey = key.substring(0, colon);
                    String metaKey = key.substring(colon + 1);
                    if (!data.hasKey(blockKey, 8) || !data.hasKey(metaKey, 99)) break;
                    Block block = Block.getBlockFromName(data.getString(blockKey));
                    if (block == null) break;
                    int meta = data.getInteger(metaKey);
                    int turned = BlockMetaTransform.transform(block, meta, operation);
                    if (turned >= 0) data.setInteger(metaKey, turned);
                    Block turnedBlock = BlockMetaTransform.block(block, operation);
                    if (turnedBlock != null && turnedBlock != block) {
                        String turnedName = Block.blockRegistry.getNameForObject(turnedBlock);
                        if (turnedName != null) data.setString(blockKey, turnedName);
                    }
                    break;
                }
                case LIST_ORDINAL: {
                    int colon = key.indexOf(':');
                    if (colon <= 0 || colon >= key.length() - 1) break;
                    String listKey = key.substring(0, colon);
                    String sideKey = key.substring(colon + 1);
                    if (!data.hasKey(listKey, 9)) break;
                    NBTTagList list = data.getTagList(listKey, 10);
                    for (int i = 0; i < list.tagCount(); i++) {
                        NBTTagCompound entry = list.getCompoundTagAt(i);
                        NBTBase tag = entry.getTag(sideKey);
                        if (!(tag instanceof NBTBase.NBTPrimitive)) continue;
                        int value = ((NBTBase.NBTPrimitive) tag).func_150287_d();
                        if (value < 0 || value > 5) continue;
                        int turned = SchematicTransform.direction(operation, ForgeDirection.getOrientation(value)).ordinal();
                        entry.setTag(sideKey, tag instanceof NBTTagByte ? new NBTTagByte((byte) turned)
                            : tag instanceof NBTTagShort ? new NBTTagShort((short) turned) : new NBTTagInt(turned));
                    }
                    break;
                }
            }
        }
    }

    private static int mekanismBaseOrientation(int side, int blockFacing) {
        if (blockFacing == 0) {
            if (side == 0) return 2;
            if (side == 1) return 3;
            if (side == 2) return 1;
            if (side == 3) return 0;
            return side;
        }
        if (blockFacing == 1) {
            if (side == 0) return 3;
            if (side == 1) return 2;
            if (side == 2) return 0;
            if (side == 3) return 1;
            return side;
        }
        if (blockFacing == 3 || side == 1 || side == 0) {
            if (side == 2 || side == 3) return ForgeDirection.getOrientation(side).getOpposite().ordinal();
            return side;
        }
        if (blockFacing == 2) {
            if (side == 2 || side == 3) return side;
            return ForgeDirection.getOrientation(side).getOpposite().ordinal();
        }
        if (blockFacing == 4) {
            if (side == 2 || side == 3) return mekanismLeft(side).getOpposite().ordinal();
            return mekanismLeft(side).ordinal();
        }
        if (blockFacing == 5) {
            if (side == 2 || side == 3) return mekanismLeft(side).ordinal();
            return mekanismLeft(side).getOpposite().ordinal();
        }
        return side;
    }

    private static ForgeDirection mekanismLeft(int orientation) {
        switch (orientation) {
            case 2: return ForgeDirection.EAST;
            case 3: return ForgeDirection.WEST;
            case 4: return ForgeDirection.NORTH;
            default: return ForgeDirection.SOUTH;
        }
    }

    private static void transformRedNetPins(NBTTagCompound circuit, String listKey, char operation) {
        if (!circuit.hasKey(listKey, 9)) return;
        NBTTagList pins = circuit.getTagList(listKey, 10);
        for (int i = 0; i < pins.tagCount(); i++) {
            NBTTagCompound pin = pins.getCompoundTagAt(i);
            if (!pin.hasKey("buffer", 99)) continue;
            int buffer = pin.getInteger("buffer");
            if (buffer >= 0 && buffer < 6) {
                pin.setInteger("buffer", SchematicTransform.direction(operation, ForgeDirection.getOrientation(buffer)).ordinal());
            } else if (buffer >= 6 && buffer < 12) {
                pin.setInteger("buffer", SchematicTransform.direction(operation, ForgeDirection.getOrientation(buffer - 6)).ordinal() + 6);
            }
        }
    }

    /** TileEntityArclamp.updateEntity: the side a lamp sitting on `side` lights toward for its facing 0-3. */
    static int arcLampSide(int side, int facing) {
        switch (side) {
            case 0: case 1: return facing + 2;
            case 2: return facing < 2 ? facing : 7 - facing;
            case 3: return facing < 2 ? facing : facing + 2;
            case 5: return facing < 2 ? facing : 5 - facing;
            default: return facing;
        }
    }

    /** The facing of a lamp that sits on `side` after the operation and lit the turned way before it; -1 if none. */
    static int arcLamp(int side, int facing, char operation) {
        if (facing < 0 || facing > 3) return -1;
        for (ForgeDirection before : ForgeDirection.VALID_DIRECTIONS) {
            if (SchematicTransform.direction(operation, before).ordinal() != side) continue;
            ForgeDirection lit = SchematicTransform.direction(operation, ForgeDirection.getOrientation(arcLampSide(before.ordinal(), facing)));
            for (int turned = 0; turned < 4; turned++) if (arcLampSide(side, turned) == lit.ordinal()) return turned;
        }
        return -1;
    }

    /** The screen's local x and y (text up at rotation 0) for each panel facing (TileEntityInfoPanelRenderer). */
    private static final ForgeDirection[] PANEL_X = {ForgeDirection.WEST, ForgeDirection.EAST, ForgeDirection.WEST, ForgeDirection.EAST,
        ForgeDirection.SOUTH, ForgeDirection.NORTH};
    private static final ForgeDirection[] PANEL_Y = {ForgeDirection.NORTH, ForgeDirection.NORTH, ForgeDirection.UP, ForgeDirection.UP,
        ForgeDirection.UP, ForgeDirection.UP};

    /** The world direction of the screen's up for a facing and rotation (0 none, 1 -90 degrees, 2 90, 3 180). */
    static ForgeDirection panelUp(int facing, int rotation) {
        switch (rotation & 3) {
            case 1: return PANEL_X[facing];
            case 2: return PANEL_X[facing].getOpposite();
            case 3: return PANEL_Y[facing].getOpposite();
            default: return PANEL_Y[facing];
        }
    }

    /** The {facing, rotation} whose screen faces and points up the turned ways. */
    static int[] panel(int facing, int rotation, char operation) {
        ForgeDirection turned = SchematicTransform.direction(operation, ForgeDirection.getOrientation(facing));
        ForgeDirection up = SchematicTransform.direction(operation, panelUp(facing, rotation));
        for (int r = 0; r < 4; r++) if (panelUp(turned.ordinal(), r) == up) return new int[] {turned.ordinal(), r};
        return null;
    }

    /** The rules for a tile type name, for tests. */
    static List<Rule> rulesFor(String type) { return RULES.getOrDefault(type, new ArrayList<>()); }
}
