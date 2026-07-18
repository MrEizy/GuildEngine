package net.zic.guildengine.client.ui.dashboard;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.TerritoryMapViewState;
import net.zic.guildengine.client.ui.widgets.GEText;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

import java.util.function.Consumer;

public final class TerritoryPanel extends DashboardPanel {

    private String selectedAnchorId;

    public TerritoryPanel(
            UIFrame frame,
            OrganizationDashboardPayload payload,
            String initialSelectedAnchorId,
            TerritoryMapViewState mapViewState,
            Consumer<String> selectedAnchorChanged,
            Consumer<TerritoryMapViewState> mapViewRequested,
            Consumer<OrganizationDashboardPayload.TerritoryAnchorView> renameRequested
    ) {
        super(frame);

        selectedAnchorId = chooseInitialAnchor(payload, initialSelectedAnchorId, selectedAnchorChanged);
        if (!payload.featureEnabled(OrganizationDashboardPayload.FEATURE_TERRITORY)) {
            addChild(new GEText(frame, 18, 50, 500, 13,
                    Component.translatable("gui.guildengine.territory.disabled"),
                    GuildEngineTheme.TEXT_MUTED, 0.86f));
            return;
        }

        addChild(new TerritoryInfluenceMap(
                frame,
                7,
                7,
                WIDTH - 14,
                HEIGHT - 14,
                payload,
                selectedAnchorId,
                mapViewState,
                anchorId -> {
                    selectedAnchorId = anchorId == null ? "" : anchorId;
                    selectedAnchorChanged.accept(selectedAnchorId);
                },
                mapViewRequested,
                renameRequested
        ));
    }

    private static String chooseInitialAnchor(
            OrganizationDashboardPayload payload,
            String requestedAnchorId,
            Consumer<String> selectedAnchorChanged
    ) {
        if (requestedAnchorId != null
                && !requestedAnchorId.isBlank()
                && payload.territoryAnchors().stream().anyMatch(anchor -> anchor.anchorId().equals(requestedAnchorId))) {
            return requestedAnchorId;
        }
        if (payload.territoryAnchors().isEmpty()) {
            return "";
        }
        String firstId = payload.territoryAnchors().getFirst().anchorId();
        selectedAnchorChanged.accept(firstId);
        return firstId;
    }
}
