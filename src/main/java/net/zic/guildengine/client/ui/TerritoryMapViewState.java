package net.zic.guildengine.client.ui;

import net.zic.guildengine.client.ui.map.TerritoryMapZoom;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

public record TerritoryMapViewState(
        String dimensionId,
        int centerChunkX,
        int centerChunkZ,
        int radius,
        int zoomLevel,
        boolean followingPlayer,
        String modeId,
        boolean showWaypoints,
        boolean showPois,
        long requestId
) {
    public TerritoryMapViewState(
            int centerChunkX,
            int centerChunkZ,
            int radius,
            boolean followingPlayer
    ) {
        this(
                "",
                centerChunkX,
                centerChunkZ,
                radius,
                TerritoryMapZoom.levelForRadius(radius),
                followingPlayer,
                "political",
                true,
                true,
                0L
        );
    }

    public TerritoryMapViewState(
            String dimensionId,
            int centerChunkX,
            int centerChunkZ,
            int radius,
            boolean followingPlayer,
            String modeId,
            boolean showWaypoints,
            boolean showPois
    ) {
        this(
                dimensionId,
                centerChunkX,
                centerChunkZ,
                radius,
                TerritoryMapZoom.levelForRadius(radius),
                followingPlayer,
                modeId,
                showWaypoints,
                showPois,
                0L
        );
    }

    public TerritoryMapViewState {
        dimensionId = dimensionId == null ? "" : dimensionId;
        radius = Math.max(3, radius);
        zoomLevel = TerritoryMapZoom.clampLevel(zoomLevel);
        modeId = modeId == null || modeId.isBlank() ? "political" : modeId;
        requestId = Math.max(0L, requestId);
    }

    public static TerritoryMapViewState fromPayload(
            OrganizationDashboardPayload payload,
            boolean followingPlayer
    ) {
        return new TerritoryMapViewState(
                payload.territoryMapDimensionId(),
                payload.territoryMapCenterChunkX(),
                payload.territoryMapCenterChunkZ(),
                payload.territoryMapRadius(),
                TerritoryMapZoom.levelForRadius(payload.territoryMapRadius()),
                followingPlayer,
                "political",
                true,
                true,
                payload.territoryMapRequestId()
        );
    }

    public boolean matches(OrganizationDashboardPayload payload) {
        return dimensionId.equals(payload.territoryMapDimensionId())
                && centerChunkX == payload.territoryMapCenterChunkX()
                && centerChunkZ == payload.territoryMapCenterChunkZ()
                && radius == payload.territoryMapRadius()
                && payload.territoryMapRequestId() >= requestId;
    }

    public boolean sameMapWindow(TerritoryMapViewState other) {
        return other != null
                && dimensionId.equals(other.dimensionId)
                && centerChunkX == other.centerChunkX
                && centerChunkZ == other.centerChunkZ
                && radius == other.radius;
    }

    public TerritoryMapViewState centeredOn(int chunkX, int chunkZ) {
        return copy(dimensionId, chunkX, chunkZ, radius, zoomLevel, false, modeId, showWaypoints, showPois, requestId);
    }

    public TerritoryMapViewState centredOnPlayer(int chunkX, int chunkZ) {
        return copy(dimensionId, chunkX, chunkZ, radius, zoomLevel, true, modeId, showWaypoints, showPois, requestId);
    }

    public TerritoryMapViewState panned(int changeX, int changeZ) {
        return copy(
                dimensionId,
                centerChunkX + changeX,
                centerChunkZ + changeZ,
                radius,
                zoomLevel,
                false,
                modeId,
                showWaypoints,
                showPois,
                requestId
        );
    }

    public TerritoryMapViewState zoomed(int nextRadius, int nextZoomLevel) {
        return copy(
                dimensionId,
                centerChunkX,
                centerChunkZ,
                nextRadius,
                nextZoomLevel,
                followingPlayer,
                modeId,
                showWaypoints,
                showPois,
                requestId
        );
    }

    public TerritoryMapViewState withZoomLevel(int nextZoomLevel) {
        return copy(
                dimensionId,
                centerChunkX,
                centerChunkZ,
                radius,
                nextZoomLevel,
                followingPlayer,
                modeId,
                showWaypoints,
                showPois,
                requestId
        );
    }

    public TerritoryMapViewState inDimension(
            String nextDimensionId,
            int nextCenterChunkX,
            int nextCenterChunkZ,
            int nextRadius,
            int nextZoomLevel,
            boolean nextFollowingPlayer
    ) {
        return copy(
                nextDimensionId,
                nextCenterChunkX,
                nextCenterChunkZ,
                nextRadius,
                nextZoomLevel,
                nextFollowingPlayer,
                modeId,
                showWaypoints,
                showPois,
                requestId
        );
    }

    public TerritoryMapViewState withMode(String nextModeId) {
        return copy(
                dimensionId,
                centerChunkX,
                centerChunkZ,
                radius,
                zoomLevel,
                followingPlayer,
                nextModeId,
                showWaypoints,
                showPois,
                requestId
        );
    }

    public TerritoryMapViewState withWaypoints(boolean visible) {
        return copy(
                dimensionId,
                centerChunkX,
                centerChunkZ,
                radius,
                zoomLevel,
                followingPlayer,
                modeId,
                visible,
                showPois,
                requestId
        );
    }

    public TerritoryMapViewState withPois(boolean visible) {
        return copy(
                dimensionId,
                centerChunkX,
                centerChunkZ,
                radius,
                zoomLevel,
                followingPlayer,
                modeId,
                showWaypoints,
                visible,
                requestId
        );
    }

    public TerritoryMapViewState withRequestId(long nextRequestId) {
        return copy(
                dimensionId,
                centerChunkX,
                centerChunkZ,
                radius,
                zoomLevel,
                followingPlayer,
                modeId,
                showWaypoints,
                showPois,
                nextRequestId
        );
    }

    private static TerritoryMapViewState copy(
            String dimensionId,
            int centerChunkX,
            int centerChunkZ,
            int radius,
            int zoomLevel,
            boolean followingPlayer,
            String modeId,
            boolean showWaypoints,
            boolean showPois,
            long requestId
    ) {
        return new TerritoryMapViewState(
                dimensionId,
                centerChunkX,
                centerChunkZ,
                radius,
                zoomLevel,
                followingPlayer,
                modeId,
                showWaypoints,
                showPois,
                requestId
        );
    }
}
