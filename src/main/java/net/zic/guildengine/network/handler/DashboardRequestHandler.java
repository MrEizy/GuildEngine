package net.zic.guildengine.network.handler;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.zic.guildengine.network.OrganizationDashboardSync;
import net.zic.guildengine.network.payload.RequestOrganizationDashboardPayload;
import net.zic.guildengine.network.payload.TerritoryMapRequestPayload;
import net.zic.guildengine.network.payload.dashboard.DashboardPanelId;

public final class DashboardRequestHandler {

    private DashboardRequestHandler() {
    }

    public static void handleDashboardRequest(
            RequestOrganizationDashboardPayload payload,
            IPayloadContext context
    ) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }

        if (payload.requestsScreenOpen()) {
            if (!DashboardRequestLimiter.allow(player, DashboardRequestLimiter.RequestKind.OPEN_SCREEN)) {
                return;
            }
            OrganizationDashboardSync.openFor(
                    player,
                    normalizeInitialPanelId(payload.initialPanelId())
            );
            return;
        }

        if (payload.requestsPanelRefresh()) {
            if (!DashboardRequestLimiter.allow(player, DashboardRequestLimiter.RequestKind.PANEL_REFRESH)) {
                return;
            }
            OrganizationDashboardSync.silentlyRefreshPanel(
                    player,
                    normalizeInitialPanelId(payload.requestedRefreshPanelId())
            );
            return;
        }

        if (!DashboardRequestLimiter.allow(player, DashboardRequestLimiter.RequestKind.FULL_REFRESH)) {
            return;
        }

        OrganizationDashboardSync.silentlyRefresh(player);
    }

    private static String normalizeInitialPanelId(String requestedPanelId) {
        return DashboardPanelId.normalize(requestedPanelId);
    }

    public static void handleTerritoryMapRequest(
            TerritoryMapRequestPayload payload,
            IPayloadContext context
    ) {
        if (context.player() instanceof ServerPlayer player) {
            if (!DashboardRequestLimiter.allow(player, DashboardRequestLimiter.RequestKind.TERRITORY_MAP)) {
                return;
            }
            OrganizationDashboardSync.silentlyRefreshTerritoryMap(
                    player,
                    payload.dimensionId(),
                    payload.centerChunkX(),
                    payload.centerChunkZ(),
                    payload.radius(),
                    payload.requestId()
            );
        }
    }
}
