package net.zic.guildengine.network.payload.dashboard;

import net.minecraft.server.level.ServerPlayer;
import net.zic.guildengine.features.territory.TerritoryManager;
import net.zic.guildengine.util.GuildEngineGuardrails;

import static net.zic.guildengine.network.payload.OrganizationDashboardPayload.DEFAULT_TERRITORY_MAP_RADIUS;

public record DashboardPayloadRequest(
        ServerPlayer player,
        boolean openScreen,
        String panelId,
        String mapDimensionId,
        int mapCenterChunkX,
        int mapCenterChunkZ,
        int mapRadius,
        long mapRequestId,
        boolean includeTerritoryMap,
        boolean panelSpecific
) {
    public static DashboardPayloadRequest open(ServerPlayer player, String panelId) {
        String normalizedPanel = DashboardPanelId.normalize(panelId);
        return new DashboardPayloadRequest(
                player,
                true,
                normalizedPanel,
                TerritoryManager.dimensionId(player.level()),
                player.blockPosition().getX() >> 4,
                player.blockPosition().getZ() >> 4,
                DEFAULT_TERRITORY_MAP_RADIUS,
                0L,
                DashboardPanelId.TERRITORY.equals(normalizedPanel),
                true
        );
    }

    public static DashboardPayloadRequest sync(ServerPlayer player) {
        return new DashboardPayloadRequest(
                player,
                false,
                "",
                TerritoryManager.dimensionId(player.level()),
                player.blockPosition().getX() >> 4,
                player.blockPosition().getZ() >> 4,
                DEFAULT_TERRITORY_MAP_RADIUS,
                0L,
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
                TerritoryManager.dimensionId(player.level()),
                player.blockPosition().getX() >> 4,
                player.blockPosition().getZ() >> 4,
                DEFAULT_TERRITORY_MAP_RADIUS,
                0L,
                DashboardPanelId.TERRITORY.equals(normalizedPanel),
                true
        );
    }

    public static DashboardPayloadRequest territoryMap(
            ServerPlayer player,
            String dimensionId,
            int centerChunkX,
            int centerChunkZ,
            int radius,
            long requestId
    ) {
        return new DashboardPayloadRequest(
                player,
                false,
                DashboardPanelId.TERRITORY,
                dimensionId,
                centerChunkX,
                centerChunkZ,
                clampTerritoryMapRadius(radius),
                Math.max(0L, requestId),
                true,
                true
        );
    }

    public DashboardPayloadRequest {
        panelId = panelSpecific || openScreen
                ? DashboardPanelId.normalize(panelId)
                : (panelId == null ? "" : panelId);
        mapDimensionId = mapDimensionId == null || mapDimensionId.isBlank()
                ? TerritoryManager.dimensionId(player.level())
                : mapDimensionId;
        mapRadius = clampTerritoryMapRadius(mapRadius);
        mapRequestId = Math.max(0L, mapRequestId);
        if (panelSpecific && !DashboardPanelId.TERRITORY.equals(panelId)) {
            includeTerritoryMap = false;
        }
    }

    private static int clampTerritoryMapRadius(int radius) {
        return GuildEngineGuardrails.clampTerritoryMapRadius(radius);
    }
}
