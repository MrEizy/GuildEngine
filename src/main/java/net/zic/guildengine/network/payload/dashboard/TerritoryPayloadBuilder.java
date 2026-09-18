package net.zic.guildengine.network.payload.dashboard;

import net.zic.guildengine.config.Config;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.TerritoryAnchorView;

public final class TerritoryPayloadBuilder implements DashboardPayloadBuilder {

    @Override
    public void build(DashboardPayloadContext context, DashboardPayloadDraft draft) {
        draft.territoryMapIncluded = false;
        if (!Config.ENABLE_TERRITORY.get()) {
            return;
        }

        boolean includeTerritoryPanel = context.includeForPanel(DashboardPanelId.includesTerritory(context.panelId()));
        if (context.organization().isEmpty() || !includeTerritoryPanel) {
            return;
        }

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
}
