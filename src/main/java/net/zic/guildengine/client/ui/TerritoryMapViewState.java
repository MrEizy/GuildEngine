package net.zic.guildengine.client.ui;

import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

public record TerritoryMapViewState(
        int centerChunkX,
        int centerChunkZ,
        int radius,
        boolean followingPlayer,
        String modeId,
        boolean showWaypoints,
        boolean showPois
) {
    public TerritoryMapViewState(
            int centerChunkX,
            int centerChunkZ,
            int radius,
            boolean followingPlayer
    ) {
        this(centerChunkX, centerChunkZ, radius, followingPlayer, "political", true, true);
    }

    public TerritoryMapViewState {
        modeId = modeId == null || modeId.isBlank() ? "political" : modeId;
    }

    public static TerritoryMapViewState fromPayload(
            OrganizationDashboardPayload payload,
            boolean followingPlayer
    ) {
        return new TerritoryMapViewState(
                payload.territoryMapCenterChunkX(),
                payload.territoryMapCenterChunkZ(),
                payload.territoryMapRadius(),
                followingPlayer
        );
    }

    public boolean matches(OrganizationDashboardPayload payload) {
        return centerChunkX == payload.territoryMapCenterChunkX()
                && centerChunkZ == payload.territoryMapCenterChunkZ()
                && radius == payload.territoryMapRadius();
    }

    public boolean sameMapWindow(TerritoryMapViewState other) {
        return other != null
                && centerChunkX == other.centerChunkX
                && centerChunkZ == other.centerChunkZ
                && radius == other.radius;
    }

    public TerritoryMapViewState centeredOn(int chunkX, int chunkZ) {
        return copy(chunkX, chunkZ, radius, false, modeId, showWaypoints, showPois);
    }

    public TerritoryMapViewState centredOnPlayer(int chunkX, int chunkZ) {
        return copy(chunkX, chunkZ, radius, true, modeId, showWaypoints, showPois);
    }

    public TerritoryMapViewState panned(int changeX, int changeZ) {
        return copy(
                centerChunkX + changeX,
                centerChunkZ + changeZ,
                radius,
                false,
                modeId,
                showWaypoints,
                showPois
        );
    }

    public TerritoryMapViewState zoomed(int nextRadius) {
        return copy(centerChunkX, centerChunkZ, nextRadius, followingPlayer, modeId, showWaypoints, showPois);
    }

    public TerritoryMapViewState withMode(String nextModeId) {
        return copy(centerChunkX, centerChunkZ, radius, followingPlayer, nextModeId, showWaypoints, showPois);
    }

    public TerritoryMapViewState withWaypoints(boolean visible) {
        return copy(centerChunkX, centerChunkZ, radius, followingPlayer, modeId, visible, showPois);
    }

    public TerritoryMapViewState withPois(boolean visible) {
        return copy(centerChunkX, centerChunkZ, radius, followingPlayer, modeId, showWaypoints, visible);
    }

    private static TerritoryMapViewState copy(
            int centerChunkX,
            int centerChunkZ,
            int radius,
            boolean followingPlayer,
            String modeId,
            boolean showWaypoints,
            boolean showPois
    ) {
        return new TerritoryMapViewState(
                centerChunkX,
                centerChunkZ,
                radius,
                followingPlayer,
                modeId,
                showWaypoints,
                showPois
        );
    }
}
