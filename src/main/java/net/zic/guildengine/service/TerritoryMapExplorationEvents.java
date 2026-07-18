package net.zic.guildengine.service;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.zic.guildengine.config.Config;
import net.zic.guildengine.features.territory.map.TerritoryMapExplorationManager;

public final class TerritoryMapExplorationEvents {

    private TerritoryMapExplorationEvents() {
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!Config.ENABLE_TERRITORY.get()
                || !(event.getEntity() instanceof ServerPlayer player)
                || player.level().getGameTime() % 20L != 0L) {
            return;
        }

        TerritoryMapExplorationManager.get(player.level().getServer())
                .markAround(player, TerritoryMapExplorationManager.DEFAULT_REVEAL_RADIUS);
    }
}
