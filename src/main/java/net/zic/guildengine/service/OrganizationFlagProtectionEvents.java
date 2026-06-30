package net.zic.guildengine.service;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.zic.guildengine.config.Config;
import net.zic.guildengine.content.block.ModBlocks;
import net.zic.guildengine.features.territory.TerritoryManager;
import net.zic.guildengine.features.territory.TerritoryTags;

public final class OrganizationFlagProtectionEvents {

    private OrganizationFlagProtectionEvents() {
    }

    public static void onPlaceBlock(BlockEvent.EntityPlaceEvent event) {
        if (!Config.ENABLE_TERRITORY.get()
                || !Config.ALLOW_TAGGED_STANDARD_BLOCKS.get()
                || !(event.getEntity() instanceof ServerPlayer player)
                || !event.getPlacedBlock().is(TerritoryTags.ORGANIZATION_STANDARDS)
                || event.getPlacedBlock().is(ModBlocks.ORGANIZATION_FLAG)) {
            return;
        }

        ServerLevel level = player.level();
        TerritoryManager manager = TerritoryManager.get(level.getServer());
        String sourceBlockId = BuiltInRegistries.BLOCK.getKey(event.getPlacedBlock().getBlock()).toString();
        TerritoryManager.PlacementStatus status = manager.establishTaggedStandard(
                player,
                level,
                event.getPos(),
                sourceBlockId
        );

        if (status != TerritoryManager.PlacementStatus.SUCCESS) {
            event.setCanceled(true);
            notifyPlacementFailure(player, status);
        }
    }

    public static void onBreakBlock(BreakBlockEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) {
            return;
        }

        boolean standardBlock = event.getState().is(ModBlocks.ORGANIZATION_FLAG)
                || event.getState().is(TerritoryTags.ORGANIZATION_STANDARDS);
        if (!standardBlock) {
            return;
        }

        TerritoryManager manager = TerritoryManager.get(player.level().getServer());
        if (!manager.mayBreakStandard(player, player.level(), event.getPos())) {
            event.setNotifyClient(true);
            event.setCanceled(true);
            player.sendSystemMessage(Component.translatable(
                    "message.guildengine.territory.flag_protected",
                    Config.ORGANIZATION_SINGULAR.get()
            ));
            return;
        }

        if (!event.getState().is(ModBlocks.ORGANIZATION_FLAG)) {
            manager.removeAnchorAt(player.level(), event.getPos());
        }
    }

    private static void notifyPlacementFailure(ServerPlayer player, TerritoryManager.PlacementStatus status) {
        String noun = Config.ORGANIZATION_SINGULAR.get();
        Component message = switch (status) {
            case FEATURE_DISABLED -> Component.translatable("message.guildengine.territory.disabled");
            case NOT_IN_ORGANIZATION -> Component.translatable("message.guildengine.territory.place_members_only", noun);
            case NO_PERMISSION -> Component.translatable("message.guildengine.territory.no_place_permission");
            case FLAG_LIMIT_REACHED -> Component.translatable("message.guildengine.territory.flag_limit", noun);
            case OVERLAPS_FOREIGN_TERRITORY -> Component.translatable("message.guildengine.territory.place_overlap", noun);
            case SUCCESS -> null;
        };

        if (message != null) {
            player.sendSystemMessage(message);
        }
    }
}
