package net.zic.guildengine.api.territory;

import net.minecraft.core.BlockPos;
import net.zic.guildengine.territory.TerritoryAnchor;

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

    public boolean usesBuiltInStandard() {
        return TerritoryAnchor.BUILT_IN_STANDARD_BLOCK_ID.equals(sourceBlockId);
    }
}
