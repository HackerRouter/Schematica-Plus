package com.github.lunatrius.schematica.client.util;

import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;

import cpw.mods.fml.common.FMLCommonHandler;

public class WorldServerName {

    public static String worldServerName(Minecraft mc, World world) {
        String worldOrServerName;
        if (mc.isSingleplayer()) {
            MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
            String folder = server == null || server.getFolderName() == null ? "unknown" : server.getFolderName();
            worldOrServerName = "save:" + folder;
        } else {
            ServerData data = mc.func_147104_D();
            String ip = data == null || data.serverIP == null || data.serverIP.trim().isEmpty()
                ? "unknown" : data.serverIP.toLowerCase(Locale.ROOT);
            worldOrServerName = "server:" + ip;
        }
        return worldOrServerName + "|dimension:" + (world == null ? 0 : world.provider.dimensionId);
    }
}
