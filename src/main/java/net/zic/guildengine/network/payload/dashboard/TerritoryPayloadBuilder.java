package net.zic.guildengine.network.payload.dashboard;

import net.minecraft.server.level.ServerLevel;
import net.zic.guildengine.api.territory.TerritoryApi;
import net.zic.guildengine.api.territory.map.TerritoryMapApi;
import net.zic.guildengine.api.territory.map.TerritoryMapQuery;
import net.zic.guildengine.config.Config;
import net.zic.guildengine.features.territory.TerritoryManager;
import net.zic.guildengine.features.territory.map.TerritoryMapDimensionAccess;
import net.zic.guildengine.features.territory.map.TerritoryMapExplorationManager;
import net.zic.guildengine.features.territory.map.TerritoryMapWaypointManager;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.TerritoryAnchorView;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.TerritoryInfluenceView;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.TerritoryMapPoiView;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.TerritoryMapWaypointView;

import java.util.List;

public final class TerritoryPayloadBuilder implements DashboardPayloadBuilder {
    @Override
    public void build(DashboardPayloadContext context, DashboardPayloadDraft draft) {
        if (!Config.ENABLE_TERRITORY.get()) {
            draft.territoryMapIncluded = false;
            return;
        }

        boolean includeTerritoryPanel = context.includeForPanel(DashboardPanelId.includesTerritory(context.panelId()));
        boolean includeInfluence = context.organization().isPresent() && includeTerritoryPanel;
        boolean includeMap = context.request().includeTerritoryMap();

        if (context.organization().isPresent() && includeTerritoryPanel) {
            var organization = context.organization().get();
            draft.territoryAnchors = context.services().territory().anchorsFor(organization.id()).stream()
                    .map(anchor -> new TerritoryAnchorView(
                            anchor.id().toString(),
                            anchor.displayName(),
                            anchor.dimensionId(),
                            anchor.x(),
                            anchor.y(),
                            anchor.z(),
                            anchor.tierLevel(),
                            anchor.radiusChunks(),
                            anchor.coveredChunkCount()
                    ))
                    .toList();
        }

        if (includeInfluence) {
            TerritoryApi.findInfluenceFor(context.player()).ifPresent(influence -> {
                draft.hasCurrentTerritoryInfluence = true;
                draft.currentTerritoryInfluence = new TerritoryInfluenceView(
                        influence.organizationName(),
                        influence.anchorName(),
                        influence.dimensionId(),
                        influence.anchorPosition().getX(),
                        influence.anchorPosition().getY(),
                        influence.anchorPosition().getZ(),
                        influence.tier(),
                        influence.radiusChunks(),
                        influence.coveredChunks(),
                        (int) Math.round(influence.distanceFromAnchor()),
                        influence.viewerRelationship().name()
                );
            });
        }

        if (!includeMap) {
            draft.territoryMapIncluded = false;
            return;
        }

        TerritoryManager territoryManager = context.services().territory();
        TerritoryMapExplorationManager explorationManager = TerritoryMapExplorationManager.get(context.server());
        explorationManager.markAround(context.player(), TerritoryMapExplorationManager.DEFAULT_REVEAL_RADIUS);

        List<String> availableDimensions = TerritoryMapDimensionAccess.availableDimensions(
                context.player(),
                territoryManager,
                context.organization()
        );
        ServerLevel level = TerritoryMapDimensionAccess.resolve(
                context.player(),
                context.request().mapDimensionId(),
                availableDimensions
        );
        String dimensionId = TerritoryManager.dimensionId(level);
        TerritoryMapQuery mapQuery = new TerritoryMapQuery(
                context.player(),
                level,
                draft.territoryMapCenterChunkX,
                draft.territoryMapCenterChunkZ,
                draft.territoryMapRadius
        );

        draft.territoryMapIncluded = true;
        draft.territoryMapDimensionId = dimensionId;
        draft.territoryMapAvailableDimensions = availableDimensions;
        draft.territoryMapPlayerDimensionId = TerritoryManager.dimensionId(context.player().level());
        draft.territoryMapPlayerBlockX = context.player().blockPosition().getX();
        draft.territoryMapPlayerBlockZ = context.player().blockPosition().getZ();
        draft.territoryMapPlayerYaw = Math.round(context.player().getYRot());
        draft.territoryMapChunks = DashboardPayloadViews.createProfiledTerritoryMap(
                context.player(),
                level,
                territoryManager,
                context.services().organizations(),
                explorationManager,
                draft.territoryMapCenterChunkX,
                draft.territoryMapCenterChunkZ,
                draft.territoryMapRadius
        );
        draft.territoryMapWaypoints = TerritoryMapWaypointManager.get(context.server())
                .waypointsForMap(
                        context.player(),
                        dimensionId,
                        draft.territoryMapCenterChunkX,
                        draft.territoryMapCenterChunkZ,
                        draft.territoryMapRadius
                )
                .stream()
                .map(waypoint -> new TerritoryMapWaypointView(
                        waypoint.id().toString(),
                        waypoint.displayName(),
                        waypoint.x(),
                        waypoint.y(),
                        waypoint.z(),
                        waypoint.color()
                ))
                .toList();
        draft.territoryMapPois = TerritoryMapApi.collectPois(mapQuery).stream()
                .map(poi -> new TerritoryMapPoiView(
                        poi.id(),
                        poi.typeId(),
                        poi.label(),
                        poi.detail(),
                        poi.icon().id(),
                        poi.position().getX(),
                        poi.position().getY(),
                        poi.position().getZ(),
                        poi.color()
                ))
                .toList();
    }
}
