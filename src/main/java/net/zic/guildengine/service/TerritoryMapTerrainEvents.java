package net.zic.guildengine.service;

import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.zic.guildengine.api.territory.TerritoryApi;

public final class TerritoryMapTerrainEvents {

    private TerritoryMapTerrainEvents() {
    }

    public static void onPlaceBlock(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() != null && event.getEntity().level() instanceof ServerLevel level) {
            TerritoryApi.invalidateTerrainAt(level, event.getPos());
        }
    }

    public static void onBreakBlock(BreakBlockEvent event) {
        if (event.getPlayer().level() instanceof ServerLevel level) {
            TerritoryApi.invalidateTerrainAt(level, event.getPos());
        }
    }
}
