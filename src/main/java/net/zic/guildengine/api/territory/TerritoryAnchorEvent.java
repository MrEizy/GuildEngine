package net.zic.guildengine.api.territory;

import net.minecraft.core.BlockPos;

import java.util.UUID;

public record TerritoryAnchorEvent(
        UUID anchorId,
        UUID organizationId,
        String anchorName,
        String dimensionId,
        BlockPos position,
        int tier,
        int radiusChunks,
        String sourceBlockId
) {
}
