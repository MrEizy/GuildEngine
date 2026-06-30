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
            OrganizationDashboardSync.openFor(
                    player,
                    normalizeInitialPanelId(payload.initialPanelId())
            );
            return;
        }

        if (payload.requestsPanelRefresh()) {
            OrganizationDashboardSync.silentlyRefreshPanel(
                    player,
                    normalizeInitialPanelId(payload.requestedRefreshPanelId())
            );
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
            OrganizationDashboardSync.silentlyRefreshTerritoryMap(
                    player,
                    payload.centerChunkX(),
                    payload.centerChunkZ(),
                    payload.radius()
            );
        }
    }
}
