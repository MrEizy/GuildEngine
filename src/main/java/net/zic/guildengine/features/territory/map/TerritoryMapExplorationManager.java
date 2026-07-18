package net.zic.guildengine.features.territory.map;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.zic.guildengine.features.territory.TerritoryManager;

import java.util.Set;

public final class TerritoryMapExplorationManager {

    public static final int DEFAULT_REVEAL_RADIUS = 2;

    private final TerritoryMapExplorationSavedData data;

    private TerritoryMapExplorationManager(MinecraftServer server) {
        this.data = TerritoryMapExplorationSavedData.get(server);
    }

    public static TerritoryMapExplorationManager get(MinecraftServer server) {
        return new TerritoryMapExplorationManager(server);
    }

    public void markAround(ServerPlayer player, int radius) {
        int acceptedRadius = Math.max(0, radius);
        String dimensionId = TerritoryManager.dimensionId(player.level());
        int centerChunkX = player.blockPosition().getX() >> 4;
        int centerChunkZ = player.blockPosition().getZ() >> 4;

        for (int offsetZ = -acceptedRadius; offsetZ <= acceptedRadius; offsetZ++) {
            for (int offsetX = -acceptedRadius; offsetX <= acceptedRadius; offsetX++) {
                data.markExplored(
                        player.getUUID(),
                        dimensionId,
                        centerChunkX + offsetX,
                        centerChunkZ + offsetZ
                );
            }
        }
    }

    public boolean isExplored(ServerPlayer player, String dimensionId, int chunkX, int chunkZ) {
        return data.isExplored(player.getUUID(), dimensionId, chunkX, chunkZ);
    }

    public Set<String> exploredDimensions(ServerPlayer player) {
        return data.exploredDimensions(player.getUUID());
    }
}
