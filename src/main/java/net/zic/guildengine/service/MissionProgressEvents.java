package net.zic.guildengine.service;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.zic.guildengine.features.mission.MissionManager;
import net.zic.guildengine.network.OrganizationDashboardSync;
import net.zic.guildengine.organization.Organization;
import net.zic.guildengine.organization.OrganizationManager;

import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class MissionProgressEvents {

    private MissionProgressEvents() {
    }

    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }

        MissionManager manager = MissionManager.get(player.level().getServer());
        if (manager.recordEntityKill(player, event.getEntity().getType())) {
            refreshOrganizationDashboards(player);
        }
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || player.level().getGameTime() % 20L != 0L) {
            return;
        }

        MissionManager manager = MissionManager.get(player.level().getServer());
        if (manager.updateTrackedObjectives(player)) {
            refreshOrganizationDashboards(player);
        }
    }

    private static void refreshOrganizationDashboards(ServerPlayer player) {
        Optional<Organization> organization = OrganizationManager.get(player.level().getServer())
                .findOrganizationForPlayer(player.getUUID());
        if (organization.isEmpty()) {
            return;
        }

        Set<UUID> targets = new LinkedHashSet<>();
        OrganizationDashboardSync.addOrganizationMembers(targets, organization.get());
        OrganizationDashboardSync.silentlyRefreshOnlinePlayers(player.level().getServer(), targets);
    }
}
