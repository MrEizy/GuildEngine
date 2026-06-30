package net.zic.guildengine.api.territory;

import net.minecraft.core.BlockPos;
import net.zic.guildengine.features.territory.TerritoryAnchor;

import java.util.UUID;

public record TerritoryInfluenceContext(
        UUID anchorId,
        UUID organizationId,
        String organizationName,
        String anchorName,
        String dimensionId,
        BlockPos anchorPosition,
        int tier,
        int radiusChunks,
        int coveredChunks,
        double distanceFromAnchor,
        TerritoryRelationship viewerRelationship,
        String sourceBlockId
) {

    public boolean viewerIsMember() {
        return viewerRelationship == TerritoryRelationship.MEMBER;
    }

    public boolean viewerIsAllied() {
        return viewerRelationship == TerritoryRelationship.ALLIED;
    }

    public boolean viewerIsForeign() {
        return viewerRelationship == TerritoryRelationship.FOREIGN;
    }

    public int centerChunkX() {
        return anchorPosition.getX() >> 4;
    }

    public int centerChunkZ() {
        return anchorPosition.getZ() >> 4;
    }

    public int minimumChunkX() {
        return centerChunkX() - radiusChunks;
    }

    public int maximumChunkX() {
        return centerChunkX() + radiusChunks;
    }

    public int minimumChunkZ() {
        return centerChunkZ() - radiusChunks;
    }

    public int maximumChunkZ() {
        return centerChunkZ() + radiusChunks;
    }

    public int minimumBlockX() {
        return minimumChunkX() << 4;
    }

    public int maximumBlockX() {
        return ((maximumChunkX() + 1) << 4) - 1;
    }

    public int minimumBlockZ() {
        return minimumChunkZ() << 4;
    }

    public int maximumBlockZ() {
        return ((maximumChunkZ() + 1) << 4) - 1;
    }

    public boolean usesBuiltInStandard() {
        return TerritoryAnchor.BUILT_IN_STANDARD_BLOCK_ID.equals(sourceBlockId);
    }

    public boolean usesBuiltInOrganizationFlag() {
        return usesBuiltInStandard();
    }
}
