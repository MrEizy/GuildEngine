package net.zic.guildengine.client.ui.container;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.TerritoryMapViewState;
import net.zic.guildengine.client.ui.element.UiButton;
import net.zic.guildengine.client.ui.element.UiSurface;
import net.zic.guildengine.client.ui.element.UiText;
import net.zic.guildengine.network.payload.DashboardActionPayload;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import net.zic.guildengine.organization.OrganizationPermission;

import java.util.function.Consumer;

public final class TerritoryPanel extends UiSurface {

    private final UIFrame frame;
    private final OrganizationDashboardPayload payload;
    private final Consumer<String> selectedAnchorChanged;
    private final Consumer<TerritoryMapViewState> mapViewRequested;
    private final Consumer<OrganizationDashboardPayload.TerritoryAnchorView> renameRequested;
    private final RenderableElement detailHost;
    private final TerritoryInfluenceMap influenceMap;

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
        super(frame, 8, 84, GuildEngineTheme.DASHBOARD_WIDTH - 16, 258,
                GuildEngineTheme.PANEL, GuildEngineTheme.BORDER);

        this.frame = frame;
        this.payload = payload;
        this.selectedAnchorChanged = selectedAnchorChanged;
        this.mapViewRequested = mapViewRequested;
        this.renameRequested = renameRequested;
        this.detailHost = new RenderableElement(frame, 0, 0);
        this.selectedAnchorId = chooseInitialAnchor(initialSelectedAnchorId);

        addChild(new UiText(frame, 18, 12, 282, 18,
                Component.translatable("gui.guildengine.territory.title"), GuildEngineTheme.GOLD, 1.4f));

        if (!payload.featureEnabled(OrganizationDashboardPayload.FEATURE_TERRITORY)) {
            addChild(new UiText(frame, 18, 50, 500, 13,
                    Component.translatable("gui.guildengine.territory.disabled"),
                    GuildEngineTheme.TEXT_MUTED, 0.86f));
            influenceMap = null;
            return;
        }

        buildCurrentLocationCard(frame, payload);

        influenceMap = new TerritoryInfluenceMap(
                frame, 18, 45, 390, 198, payload, selectedAnchorId,
                this::selectAnchor, this.mapViewRequested
        );
        addChild(influenceMap);

        if (!payload.hasOrganization()) {
            addChild(new UiText(frame, 421, 95, 188, 32,
                    Component.translatable("gui.guildengine.territory.join_to_manage"),
                    GuildEngineTheme.TEXT_MUTED, 0.82f));
            return;
        }

        addChild(new UiText(frame, 421, 86, 195, 10,
                Component.translatable(
                        "gui.guildengine.territory.your_standards",
                        payload.territoryAnchors().size(), payload.maximumTerritoryFlags()
                ),
                GuildEngineTheme.TEXT_MUTED, 0.76f));

        addChild(new ScrollableTerritoryAnchorList(
                frame, 421, 101, 195, 58, payload, selectedAnchorId, this::selectAnchor));
        addChild(detailHost);
        rebuildDetailCard();
    }

    private String chooseInitialAnchor(String requestedAnchorId) {
        if (requestedAnchorId != null && !requestedAnchorId.isBlank()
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

    private void selectAnchor(String anchorId) {
        selectedAnchorId = anchorId == null ? "" : anchorId;
        selectedAnchorChanged.accept(selectedAnchorId);
        if (influenceMap != null) {
            influenceMap.setSelectedAnchorId(selectedAnchorId);
        }
        rebuildDetailCard();
    }

    private void rebuildDetailCard() {
        detailHost.removeChildren();
        UiSurface card = new UiSurface(frame, 421, 166, 195, 77,
                GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER);

        OrganizationDashboardPayload.TerritoryAnchorView selected = payload.territoryAnchors().stream()
                .filter(anchor -> anchor.anchorId().equals(selectedAnchorId))
                .findFirst()
                .orElse(null);

        if (selected == null) {
            card.addChild(new UiText(frame, 10, 15, 174, 25,
                    Component.translatable(payload.territoryAnchors().isEmpty()
                            ? "gui.guildengine.territory.place_flag"
                            : "gui.guildengine.territory.select_standard"),
                    GuildEngineTheme.TEXT_MUTED, 0.78f));
            detailHost.addChild(card);
            return;
        }

        card.addChild(new UiText(frame, 9, 7, 178, 11,
                Component.literal(selected.displayName()), GuildEngineTheme.TEXT_PRIMARY, 0.84f));
        card.addChild(new UiText(frame, 9, 20, 177, 10,
                Component.translatable("gui.guildengine.territory.coordinates",
                        shortDimension(selected.dimensionId()), selected.x(), selected.z()),
                GuildEngineTheme.TEXT_MUTED, 0.68f));
        card.addChild(new UiText(frame, 9, 33, 177, 10,
                Component.translatable("gui.guildengine.territory.tier_chunks", selected.tier(), selected.coveredChunks()),
                GuildEngineTheme.JADE, 0.72f));

        boolean mayManage = payload.viewerHasPermission(OrganizationPermission.CLAIM_TERRITORY);
        UiButton rename = new UiButton(frame, 9, 51, 82, 18,
                Component.translatable("gui.guildengine.rename"), () -> renameRequested.accept(selected));
        rename.setDisabled(!mayManage);
        card.addChild(rename);

        UiButton upgrade = new UiButton(frame, 101, 51, 85, 18,
                Component.translatable(selected.tier() >= 4
                        ? "gui.guildengine.territory.max_tier"
                        : "gui.guildengine.territory.upgrade"),
                () -> ClientPacketDistributor.sendToServer(
                        DashboardActionPayload.upgradeTerritoryAnchor(selected.anchorId())
                ));
        upgrade.setDisabled(!mayManage || selected.tier() >= 4);
        card.addChild(upgrade);
        detailHost.addChild(card);
    }

    private void buildCurrentLocationCard(UIFrame frame, OrganizationDashboardPayload payload) {
        UiSurface card = new UiSurface(frame, 421, 9, 195, 67,
                GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER);

        card.addChild(new UiText(frame, 9, 8, 177, 10,
                Component.translatable("gui.guildengine.territory.current_location"),
                GuildEngineTheme.TEXT_MUTED, 0.74f));

        if (!payload.hasCurrentTerritoryInfluence()) {
            card.addChild(new UiText(frame, 9, 28, 177, 24,
                    Component.translatable("gui.guildengine.territory.outside_influence"),
                    GuildEngineTheme.TEXT_PRIMARY, 0.82f));
            addChild(card);
            return;
        }

        OrganizationDashboardPayload.TerritoryInfluenceView influence = payload.currentTerritoryInfluence();
        card.addChild(new UiText(frame, 9, 24, 177, 11,
                Component.translatable(relationshipTranslationKey(influence.relationshipId())),
                relationColor(influence.relationshipId()), 0.78f));
        card.addChild(new UiText(frame, 9, 38, 177, 10,
                Component.literal(influence.organizationName()), GuildEngineTheme.TEXT_PRIMARY, 0.74f));
        card.addChild(new UiText(frame, 9, 52, 177, 10,
                Component.translatable("gui.guildengine.territory.anchor_distance",
                        influence.anchorName(), influence.tier(), influence.distanceBlocks()),
                GuildEngineTheme.TEXT_MUTED, 0.67f));
        addChild(card);
    }

    private static String relationshipTranslationKey(String relationshipId) {
        return switch (relationshipId) {
            case "MEMBER" -> "gui.guildengine.territory.relation.home";
            case "ALLIED" -> "gui.guildengine.territory.relation.allied";
            case "FOREIGN" -> "gui.guildengine.territory.relation.foreign";
            default -> "gui.guildengine.territory.relation.controlled";
        };
    }

    private static int relationColor(String relationshipId) {
        return switch (relationshipId) {
            case "MEMBER" -> GuildEngineTheme.JADE;
            case "ALLIED" -> GuildEngineTheme.GOLD_MUTED;
            case "FOREIGN" -> GuildEngineTheme.DANGER;
            default -> GuildEngineTheme.TEXT_MUTED;
        };
    }

    private static String shortDimension(String dimensionId) {
        int colon = dimensionId.indexOf(':');
        return colon >= 0 && colon + 1 < dimensionId.length()
                ? dimensionId.substring(colon + 1)
                : dimensionId;
    }
}
