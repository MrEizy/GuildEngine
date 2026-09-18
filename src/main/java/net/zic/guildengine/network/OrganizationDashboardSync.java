package net.zic.guildengine.network;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import net.zic.guildengine.organization.Organization;
import net.zic.guildengine.organization.OrganizationMember;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;


public final class OrganizationDashboardSync {

    private OrganizationDashboardSync() {
    }

    public static void openFor(ServerPlayer player) {
        openFor(player, "dashboard");
    }

    public static void openFor(ServerPlayer player, String initialPanelId) {
        PacketDistributor.sendToPlayer(
                player,
                OrganizationDashboardPayload.openFor(player, initialPanelId)
        );
    }

    public static void silentlyRefresh(ServerPlayer player) {
        PacketDistributor.sendToPlayer(
                player,
                OrganizationDashboardPayload.syncFor(player)
        );
    }

    public static void silentlyRefreshPanel(ServerPlayer player, String panelId) {
        PacketDistributor.sendToPlayer(
                player,
                OrganizationDashboardPayload.syncForPanel(player, panelId)
        );
    }

    public static void silentlyRefreshTerritoryMap(
            ServerPlayer player,
            String dimensionId,
            int centerChunkX,
            int centerChunkZ,
            int radius,
            long requestId
    ) {
        PacketDistributor.sendToPlayer(
                player,
                OrganizationDashboardPayload.syncForTerritoryMap(
                        player,
                        dimensionId,
                        centerChunkX,
                        centerChunkZ,
                        radius,
                        requestId
                )
        );
    }

    public static void silentlyRefreshTerritoryMap(ServerPlayer player) {
        silentlyRefreshTerritoryMap(
                player,
                net.zic.guildengine.features.territory.TerritoryManager.dimensionId(player.level()),
                player.blockPosition().getX() >> 4,
                player.blockPosition().getZ() >> 4,
                OrganizationDashboardPayload.DEFAULT_TERRITORY_MAP_RADIUS,
                0L
        );
    }

    public static void silentlyRefreshOnlinePlayers(
            MinecraftServer server,
            Collection<UUID> playerIds
    ) {
        for (UUID playerId : playerIds) {
            ServerPlayer player = server.getPlayerList().getPlayer(playerId);

            if (player != null) {
                silentlyRefresh(player);
            }
        }
    }

    public static void silentlyRefreshOnlinePlayersWithTerritoryMap(
            MinecraftServer server,
            Collection<UUID> playerIds
    ) {
        for (UUID playerId : playerIds) {
            ServerPlayer player = server.getPlayerList().getPlayer(playerId);

            if (player != null) {
                silentlyRefreshPanel(player, "territory");
            }
        }
    }

    public static void addOrganizationMembers(
            Set<UUID> targets,
            Organization organization
    ) {
        for (OrganizationMember member : organization.members()) {
            targets.add(member.playerId());
        }
    }
}
