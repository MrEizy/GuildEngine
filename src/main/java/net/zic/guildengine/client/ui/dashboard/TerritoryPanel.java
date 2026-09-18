package net.zic.guildengine.client.ui.dashboard;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.widgets.GEButton;
import net.zic.guildengine.client.ui.widgets.GEPanel;
import net.zic.guildengine.client.ui.widgets.GEText;
import net.zic.guildengine.network.payload.DashboardActionPayload;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import net.zic.guildengine.organization.OrganizationPermission;

import java.util.function.Consumer;

public final class TerritoryPanel extends DashboardPanel {

    private final UIFrame frame;
    private final OrganizationDashboardPayload payload;
    private final Consumer<String> selectedAnchorChanged;
    private final Consumer<OrganizationDashboardPayload.TerritoryAnchorView> renameRequested;
    private final RenderableElement detailHost;
    private final ScrollableTerritoryAnchorList anchorList;
    private String selectedAnchorId;

    public TerritoryPanel(
            UIFrame frame,
            OrganizationDashboardPayload payload,
            String initialSelectedAnchorId,
            Consumer<String> selectedAnchorChanged,
            Consumer<OrganizationDashboardPayload.TerritoryAnchorView> renameRequested
    ) {
        super(frame);
        this.frame = frame;
        this.payload = payload;
        this.selectedAnchorChanged = selectedAnchorChanged;
        this.renameRequested = renameRequested;

        addChild(new GEText(frame, 18, 16, 300, 18,
                Component.translatable("gui.guildengine.territory.title"), GuildEngineTheme.GOLD, 1.4f));

        if (!payload.featureEnabled(OrganizationDashboardPayload.FEATURE_TERRITORY)) {
            addChild(new GEText(frame, 18, 50, 500, 13,
                    Component.translatable("gui.guildengine.territory.disabled"), GuildEngineTheme.TEXT_MUTED, 0.86f));
            anchorList = null;
            detailHost = null;
            return;
        }

        if (!payload.hasOrganization()) {
            addChild(new GEText(frame, 18, 50, 500, 13,
                    Component.translatable("gui.guildengine.territory.join_to_manage"), GuildEngineTheme.TEXT_MUTED, 0.86f));
            anchorList = null;
            detailHost = null;
            return;
        }

        addChild(new GEText(frame, 18, 39, 420, 12,
                Component.translatable("gui.guildengine.territory.map_open_hint"), GuildEngineTheme.TEXT_MUTED, 0.80f));

        boolean mayManage = payload.viewerHasPermission(OrganizationPermission.CLAIM_TERRITORY);
        boolean atStandardLimit = payload.maximumTerritoryFlags() > 0
                && payload.territoryAnchors().size() >= payload.maximumTerritoryFlags();
        String getStandardKey = !mayManage
                ? "gui.guildengine.territory.get_standard.no_permission"
                : atStandardLimit
                ? "gui.guildengine.territory.get_standard.limit"
                : "gui.guildengine.territory.get_standard";
        GEButton getStandard = new GEButton(
                frame,
                486,
                31,
                130,
                24,
                Component.translatable(getStandardKey),
                () -> ClientPacketDistributor.sendToServer(DashboardActionPayload.requestTerritoryStandard())
        );
        getStandard.setDisabled(!mayManage || atStandardLimit);
        addChild(getStandard);

        selectedAnchorId = chooseInitialAnchor(payload, initialSelectedAnchorId);
        anchorList = new ScrollableTerritoryAnchorList(
                frame,
                18,
                60,
                228,
                184,
                payload,
                selectedAnchorId,
                this::selectAnchor
        );
        detailHost = new RenderableElement(frame, 0, 0);
        addChild(anchorList);
        addChild(detailHost);

        if (selectedAnchorId.isBlank()) {
            detailHost.addChild(emptyDetail());
        } else {
            showSelectedDetail();
        }
    }

    private void selectAnchor(String anchorId) {
        selectedAnchorId = anchorId == null ? "" : anchorId;
        selectedAnchorChanged.accept(selectedAnchorId);
        showSelectedDetail();
    }

    private void showSelectedDetail() {
        detailHost.removeChildren();
        OrganizationDashboardPayload.TerritoryAnchorView selected = selectedAnchor();
        detailHost.addChild(selected == null ? emptyDetail() : detailFor(selected));
    }

    private RenderableElement emptyDetail() {
        GEPanel detail = new GEPanel(frame, 256, 60, 360, 184, GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER);
        detail.addChild(new GEText(frame, 14, 18, 330, 13,
                Component.translatable("gui.guildengine.territory.no_standards"), GuildEngineTheme.TEXT_MUTED, 0.86f));
        detail.addChild(new GEText(frame, 14, 38, 330, 24,
                Component.translatable("gui.guildengine.territory.place_flag"), GuildEngineTheme.TEXT_MUTED, 0.72f));
        return detail;
    }

    private RenderableElement detailFor(OrganizationDashboardPayload.TerritoryAnchorView anchor) {
        GEPanel detail = new GEPanel(frame, 256, 60, 360, 184, GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER);
        detail.addChild(new GEText(frame, 14, 12, 260, 14,
                anchor.displayName(), GuildEngineTheme.GOLD_MUTED, 1.0f));
        detail.addChild(new GEText(frame, 14, 38, 330, 12,
                Component.translatable("gui.guildengine.territory.coordinates", shortDimension(anchor.dimensionId()), anchor.x(), anchor.z()),
                GuildEngineTheme.TEXT_PRIMARY, 0.74f));
        detail.addChild(new GEText(frame, 14, 56, 330, 12,
                Component.translatable("gui.guildengine.territory.tier_chunks", anchor.tier(), anchor.coveredChunks()),
                GuildEngineTheme.JADE, 0.74f));
        detail.addChild(new GEText(frame, 14, 74, 330, 12,
                Component.literal("Radius: " + anchor.radiusChunks() + " chunks  |  Y: " + anchor.y()),
                GuildEngineTheme.TEXT_MUTED, 0.68f));

        boolean mayManage = payload.viewerHasPermission(OrganizationPermission.CLAIM_TERRITORY);
        GEButton rename = new GEButton(frame, 14, 140, 100, 25,
                Component.translatable("gui.guildengine.rename"), () -> renameRequested.accept(anchor));
        rename.setDisabled(!mayManage);
        detail.addChild(rename);

        GEButton upgrade = new GEButton(frame, 122, 140, 116, 25,
                Component.translatable(anchor.tier() >= 4
                        ? "gui.guildengine.territory.max_tier"
                        : "gui.guildengine.territory.upgrade"),
                () -> ClientPacketDistributor.sendToServer(DashboardActionPayload.upgradeTerritoryAnchor(anchor.anchorId())));
        upgrade.setDisabled(!mayManage || anchor.tier() >= 4);
        detail.addChild(upgrade);
        return detail;
    }

    private OrganizationDashboardPayload.TerritoryAnchorView selectedAnchor() {
        return payload.territoryAnchors().stream()
                .filter(anchor -> anchor.anchorId().equals(selectedAnchorId))
                .findFirst()
                .orElse(null);
    }

    private static String chooseInitialAnchor(OrganizationDashboardPayload payload, String requestedAnchorId) {
        if (requestedAnchorId != null
                && !requestedAnchorId.isBlank()
                && payload.territoryAnchors().stream().anyMatch(anchor -> anchor.anchorId().equals(requestedAnchorId))) {
            return requestedAnchorId;
        }
        return payload.territoryAnchors().isEmpty() ? "" : payload.territoryAnchors().getFirst().anchorId();
    }

    private static String shortDimension(String dimensionId) {
        int separator = dimensionId.indexOf(':');
        String value = separator >= 0 ? dimensionId.substring(separator + 1) : dimensionId;
        return value.replace('_', ' ');
    }
}
