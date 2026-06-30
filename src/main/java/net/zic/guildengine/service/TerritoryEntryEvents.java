package net.zic.guildengine.service;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.zic.guildengine.config.Config;
import net.zic.guildengine.api.territory.TerritoryInfluenceContext;
import net.zic.guildengine.api.territory.TerritoryRelationship;
import net.zic.guildengine.features.territory.TerritoryManager;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class TerritoryEntryEvents {

    private static final Map<UUID, String> LAST_VISIBLE_TERRITORY = new HashMap<>();

    private TerritoryEntryEvents() {
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!Config.ENABLE_TERRITORY.get()
                || !Config.SHOW_TERRITORY_ENTRY_MESSAGES.get()
                || !(event.getEntity() instanceof ServerPlayer player)
                || player.level().getGameTime() % 10L != 0L) {
            return;
        }

        Optional<TerritoryInfluenceContext> influence = TerritoryManager
                .get(player.level().getServer())
                .findInfluenceAt(
                        player.level(),
                        player.blockPosition(),
                        player.getUUID()
                );

        if (influence.isEmpty()
                || influence.get().viewerRelationship() == TerritoryRelationship.MEMBER) {
            LAST_VISIBLE_TERRITORY.remove(player.getUUID());
            return;
        }

        TerritoryInfluenceContext context = influence.get();

        String territoryKey =
                context.anchorId() + ":" + context.viewerRelationship();

        String previous =
                LAST_VISIBLE_TERRITORY.put(player.getUUID(), territoryKey);

        if (territoryKey.equals(previous)) {
            return;
        }

        String translationKey =
                context.viewerRelationship() == TerritoryRelationship.ALLIED
                        ? "message.guildengine.territory.enter_allied"
                        : "message.guildengine.territory.enter_foreign";

        Component message = Component.translatable(
                translationKey,
                context.organizationName(),
                context.anchorName()
        );


        player.connection.player.sendSystemMessage(message, true);
    }
}