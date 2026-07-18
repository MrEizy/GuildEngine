package net.zic.guildengine.network.payload;

import net.minecraft.server.level.ServerPlayer;
import net.zic.guildengine.network.payload.dashboard.DashboardPayloadAssembler;
import net.zic.guildengine.network.payload.dashboard.DashboardPayloadRequest;

public final class OrganizationDashboardSnapshotFactory {

    private OrganizationDashboardSnapshotFactory() {
    }

    public static OrganizationDashboardPayload openFor(ServerPlayer player) {
        return openFor(player, "dashboard");
    }

    public static OrganizationDashboardPayload openFor(ServerPlayer player, String initialPanelId) {
        return DashboardPayloadAssembler.create(DashboardPayloadRequest.open(player, initialPanelId));
    }

    public static OrganizationDashboardPayload syncFor(ServerPlayer player) {
        return DashboardPayloadAssembler.create(DashboardPayloadRequest.sync(player));
    }

    public static OrganizationDashboardPayload syncForPanel(ServerPlayer player, String panelId) {
        return DashboardPayloadAssembler.create(DashboardPayloadRequest.syncPanel(player, panelId));
    }

    public static OrganizationDashboardPayload syncForTerritoryMap(
            ServerPlayer player,
            String dimensionId,
            int centerChunkX,
            int centerChunkZ,
            int radius,
            long requestId
    ) {
        return DashboardPayloadAssembler.create(DashboardPayloadRequest.territoryMap(
                player,
                dimensionId,
                centerChunkX,
                centerChunkZ,
                radius,
                requestId
        ));
    }

    public static OrganizationDashboardPayload createFor(ServerPlayer player) {
        return openFor(player);
    }
}
