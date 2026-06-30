package net.zic.guildengine.network.payload.dashboard;

import net.minecraft.server.level.ServerPlayer;
import net.zic.guildengine.util.GuildEngineGuardrails;

import static net.zic.guildengine.network.payload.OrganizationDashboardPayload.DEFAULT_TERRITORY_MAP_RADIUS;

public record DashboardPayloadRequest(
        ServerPlayer player,
        boolean openScreen,
        String panelId,
        int mapCenterChunkX,
        int mapCenterChunkZ,
        int mapRadius,
        boolean includeTerritoryMap,
        boolean panelSpecific
) {
    public static DashboardPayloadRequest open(ServerPlayer player, String panelId) {
        String normalizedPanel = DashboardPanelId.normalize(panelId);
        return new DashboardPayloadRequest(
                player,
                true,
                normalizedPanel,
                player.blockPosition().getX() >> 4,
                player.blockPosition().getZ() >> 4,
                DEFAULT_TERRITORY_MAP_RADIUS,
                DashboardPanelId.TERRITORY.equals(normalizedPanel),
                true
        );
    }

    public static DashboardPayloadRequest sync(ServerPlayer player) {
        return new DashboardPayloadRequest(
                player,
                false,
                "",
                player.blockPosition().getX() >> 4,
                player.blockPosition().getZ() >> 4,
                DEFAULT_TERRITORY_MAP_RADIUS,
                false,
                false
        );
    }

    public static DashboardPayloadRequest syncPanel(ServerPlayer player, String panelId) {
        String normalizedPanel = DashboardPanelId.normalize(panelId);
        return new DashboardPayloadRequest(
                player,
                false,
                normalizedPanel,
                player.blockPosition().getX() >> 4,
                player.blockPosition().getZ() >> 4,
                DEFAULT_TERRITORY_MAP_RADIUS,
                DashboardPanelId.TERRITORY.equals(normalizedPanel),
                true
        );
    }

    public static DashboardPayloadRequest territoryMap(
            ServerPlayer player,
            int centerChunkX,
            int centerChunkZ,
            int radius
    ) {
        return new DashboardPayloadRequest(
                player,
                false,
                DashboardPanelId.TERRITORY,
                centerChunkX,
                centerChunkZ,
                clampTerritoryMapRadius(radius),
                true,
                true
        );
    }

    public DashboardPayloadRequest {
        panelId = panelSpecific || openScreen
                ? DashboardPanelId.normalize(panelId)
                : (panelId == null ? "" : panelId);
        mapRadius = clampTerritoryMapRadius(mapRadius);
        if (panelSpecific && !DashboardPanelId.TERRITORY.equals(panelId)) {
            includeTerritoryMap = false;
        }
    }

    private static int clampTerritoryMapRadius(int radius) {
        return GuildEngineGuardrails.clampTerritoryMapRadius(radius);
    }
}
