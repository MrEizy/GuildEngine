package net.zic.guildengine.api.territory.map;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.zic.guildengine.features.territory.TerritoryManager;

public record TerritoryMapQuery(
        ServerPlayer viewer,
        ServerLevel level,
        int centerChunkX,
        int centerChunkZ,
        int radius
) {
    public TerritoryMapQuery {
        if (viewer == null) {
            throw new IllegalArgumentException("viewer");
        }
        if (level == null) {
            throw new IllegalArgumentException("level");
        }
        radius = Math.max(0, radius);
    }

    public String dimensionId() {
        return TerritoryManager.dimensionId(level);
    }

    public int minimumChunkX() {
        return centerChunkX - radius;
    }

    public int maximumChunkX() {
        return centerChunkX + radius;
    }

    public int minimumChunkZ() {
        return centerChunkZ - radius;
    }

    public int maximumChunkZ() {
        return centerChunkZ + radius;
    }

    public boolean contains(BlockPos position) {
        if (position == null) {
            return false;
        }
        return containsChunk(position.getX() >> 4, position.getZ() >> 4);
    }

    public boolean containsChunk(int chunkX, int chunkZ) {
        return chunkX >= minimumChunkX()
                && chunkX <= maximumChunkX()
                && chunkZ >= minimumChunkZ()
                && chunkZ <= maximumChunkZ();
    }
}
