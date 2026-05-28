package net.zic.guildengine.client.ui;

import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

public record TerritoryMapViewState(
        int centerChunkX,
        int centerChunkZ,
        int radius,
        boolean followingPlayer
) {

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

    public TerritoryMapViewState centeredOn(int chunkX, int chunkZ) {
        return new TerritoryMapViewState(chunkX, chunkZ, radius, false);
    }

    public TerritoryMapViewState centredOnPlayer(int chunkX, int chunkZ) {
        return new TerritoryMapViewState(chunkX, chunkZ, radius, true);
    }

    public TerritoryMapViewState panned(int changeX, int changeZ) {
        return new TerritoryMapViewState(
                centerChunkX + changeX,
                centerChunkZ + changeZ,
                radius,
                false
        );
    }

    public TerritoryMapViewState zoomed(int nextRadius) {
        return new TerritoryMapViewState(centerChunkX, centerChunkZ, nextRadius, followingPlayer);
    }
}
