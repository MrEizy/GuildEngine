package net.zic.guildengine.network.payload.dashboard;

import net.zic.guildengine.config.Config;
import net.zic.guildengine.api.territory.TerritoryApi;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.TerritoryAnchorView;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.TerritoryInfluenceView;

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

        if (includeMap) {
            draft.territoryMapIncluded = true;
            draft.territoryMapChunks = DashboardPayloadViews.createProfiledTerritoryMap(
                    context.player(),
                    context.services().territory(),
                    context.services().organizations(),
                    draft.territoryMapCenterChunkX,
                    draft.territoryMapCenterChunkZ,
                    draft.territoryMapRadius
            );
            draft.territoryMapDimensionId = net.zic.guildengine.features.territory.TerritoryManager.dimensionId(context.player().level());
        } else {
            draft.territoryMapIncluded = false;
        }
    }
}
