package net.zic.guildengine.service;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.TriState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.LogicalSide;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.zic.guildengine.GuildEngine;
import net.zic.guildengine.features.territory.TerritoryProtectionService;


@EventBusSubscriber(modid = GuildEngine.MODID)
public final class GuildEngineEvents {

    private GuildEngineEvents() {
    }

    @SubscribeEvent
    public static void onTerritoryLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getSide() != LogicalSide.SERVER) {
            return;
        }

        if (event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START
                && event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.STOP) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (TerritoryProtectionService.mayInteract(player, event.getPos())) {
            return;
        }
        event.setUseBlock(TriState.FALSE);
        event.setUseItem(TriState.FALSE);
        event.setCanceled(true);
        player.sendSystemMessage(
                Component.translatable("message.guildengine.territory.protected"),
                true
        );
    }

    @SubscribeEvent
    public static void onTerritoryBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (TerritoryProtectionService.mayInteract(player, event.getPos())) {
            return;
        }
        event.setCanceled(true);
        notifyProtected(player);
    }

    @SubscribeEvent
    public static void onTerritoryRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getSide() != LogicalSide.SERVER) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (TerritoryProtectionService.mayInteract(player, event.getPos())) {
            return;
        }
        event.setCanceled(true);
        player.sendSystemMessage(
                Component.translatable("message.guildengine.territory.protected"),
                true
        );
    }

    private static void notifyProtected(ServerPlayer player) {
        player.sendSystemMessage(
                Component.translatable("message.guildengine.territory.protected"),
                true
        );
    }
}