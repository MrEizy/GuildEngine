package net.zic.guildengine.client.map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;

public final class GuildMapSession {

    private static String activeWorldKey = "";
    private static String activeDimensionId = "";

    private GuildMapSession() {
    }

    public static void tick(Minecraft minecraft) {
        if (minecraft.player == null || minecraft.level == null) {
            if (!activeWorldKey.isBlank()) {
                GuildMapTileStore.flushAll();
                GuildMapTextureCache.clear();
                GuildMapTerrainSampler.reset();
                GuildMapOverlayState.clear();
                activeWorldKey = "";
                activeDimensionId = "";
            }
            return;
        }

        String worldKey = resolveWorldKey(minecraft);
        String dimensionId = minecraft.level.dimension().identifier().toString();
        if (!worldKey.equals(activeWorldKey)) {
            activeWorldKey = worldKey;
            activeDimensionId = dimensionId;
            GuildMapTileStore.setSessionKey(worldKey);
            GuildMapTerrainSampler.reset();
            GuildMapOverlayState.clear();
        } else if (!dimensionId.equals(activeDimensionId)) {
            activeDimensionId = dimensionId;
            GuildMapTerrainSampler.reset();
        }

        GuildMapTerrainSampler.tick(minecraft);
        GuildMapTileStore.tick();
    }

    public static String currentDimensionId() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.level == null ? "" : minecraft.level.dimension().identifier().toString();
    }

    private static String resolveWorldKey(Minecraft minecraft) {
        if (minecraft.isLocalServer() && minecraft.getSingleplayerServer() != null) {
            return "singleplayer_" + minecraft.getSingleplayerServer().getWorldData().getLevelName();
        }

        ServerData server = minecraft.getCurrentServer();
        if (server != null) {
            return "server_" + server.ip;
        }

        return "connection_unknown";
    }
}
