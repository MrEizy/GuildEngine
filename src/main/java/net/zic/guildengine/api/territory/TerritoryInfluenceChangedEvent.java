package net.zic.guildengine.api.territory;

import net.minecraft.core.BlockPos;


public record TerritoryInfluenceChangedEvent(
        TerritoryAnchorEvent anchor,
        BlockPos minCorner,
        BlockPos maxCorner
) {
}
