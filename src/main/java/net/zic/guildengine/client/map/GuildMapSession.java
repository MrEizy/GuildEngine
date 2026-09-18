package net.zic.guildengine.client.map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.zic.guildengine.network.payload.GuildMapWorldIdentityRequestPayload;

import java.util.UUID;

public final class GuildMapSession {

    private static final long IDENTITY_RETRY_TICKS = 40L;
    private static ClientPacketListener activeConnection;
    private static String activeWorldId = "";
    private static String activeDimensionId = "";
    private static long nextIdentityRequestTick;

    private GuildMapSession() {
    }

    public static void tick(Minecraft minecraft) {
        if (minecraft.player == null || minecraft.level == null || minecraft.getConnection() == null) {
            if (activeConnection != null || !activeWorldId.isBlank()) {
                resetConnection();
            }
            return;
        }

        ClientPacketListener connection = minecraft.getConnection();
        String dimensionId = minecraft.level.dimension().identifier().toString();
        if (connection != activeConnection) {
            resetConnection();
            activeConnection = connection;
            activeDimensionId = dimensionId;
        } else if (!dimensionId.equals(activeDimensionId)) {
            activeDimensionId = dimensionId;
            GuildMapTerrainSampler.reset();
        }

        if (activeWorldId.isBlank()) {
            long gameTime = minecraft.level.getGameTime();
            if (gameTime >= nextIdentityRequestTick) {
                ClientPacketDistributor.sendToServer(GuildMapWorldIdentityRequestPayload.INSTANCE);
                nextIdentityRequestTick = gameTime + IDENTITY_RETRY_TICKS;
            }
            GuildMapTileStore.tick();
            return;
        }

        GuildMapTerrainSampler.tick(minecraft);
        GuildMapTileStore.tick();
    }

    public static void applyWorldIdentity(String worldId) {
        String accepted = normalizeWorldId(worldId);
        if (accepted.isBlank() || accepted.equals(activeWorldId)) {
            return;
        }

        activeWorldId = accepted;
        GuildMapTileStore.setSessionKey(accepted);
        GuildMapTerrainSampler.reset();
        GuildMapOverlayState.clear();
    }

    public static String currentDimensionId() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.level == null ? "" : minecraft.level.dimension().identifier().toString();
    }

    private static void resetConnection() {
        GuildMapTileStore.clearSession();
        GuildMapTextureCache.clear();
        GuildMapTerrainSampler.reset();
        GuildMapOverlayState.clear();
        activeConnection = null;
        activeWorldId = "";
        activeDimensionId = "";
        nextIdentityRequestTick = 0L;
    }

    private static String normalizeWorldId(String worldId) {
        try {
            return UUID.fromString(worldId).toString();
        } catch (IllegalArgumentException | NullPointerException ignored) {
            return "";
        }
    }
}
