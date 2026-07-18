package net.zic.guildengine.client.ui.dashboard;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.TerritoryMapViewState;
import net.zic.guildengine.client.ui.widgets.GEButton;
import net.zic.guildengine.client.ui.widgets.GEText;
import net.zic.guildengine.network.payload.DashboardActionPayload;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import net.zic.guildengine.organization.OrganizationPermission;

import java.util.function.Consumer;
import net.zic.guildengine.client.ui.widgets.GEPanel;

public final class TerritoryPanel extends DashboardPanel {

    private final UIFrame frame;
    private final OrganizationDashboardPayload payload;
    private final Consumer<String> selectedAnchorChanged;
    private final Consumer<TerritoryMapViewState> mapViewRequested;
    private final Consumer<OrganizationDashboardPayload.TerritoryAnchorView> renameRequested;
    private final RenderableElement detailHost;
    private final RenderableElement locationHost;
    private final TerritoryInfluenceMap influenceMap;

    private String selectedAnchorId;
    private OrganizationDashboardPayload.TerritoryMapChunkView hoveredMapCell;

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

        this.frame = frame;
        this.payload = payload;
        this.selectedAnchorChanged = selectedAnchorChanged;
        this.mapViewRequested = mapViewRequested;
        this.renameRequested = renameRequested;
        this.detailHost = new RenderableElement(frame, 0, 0);
        this.locationHost = new RenderableElement(frame, 0, 0);
        this.selectedAnchorId = chooseInitialAnchor(initialSelectedAnchorId);

        if (!payload.featureEnabled(OrganizationDashboardPayload.FEATURE_TERRITORY)) {
            addChild(new GEText(frame, 18, 50, 500, 13,
                    Component.translatable("gui.guildengine.territory.disabled"),
                    GuildEngineTheme.TEXT_MUTED, 0.86f));
            influenceMap = null;
            return;
        }

        addChild(locationHost);
        rebuildLocationCard();

        influenceMap = new TerritoryInfluenceMap(
                frame, 18, 12, 400, 231, payload, selectedAnchorId, mapViewState,
                this::selectAnchor, this.mapViewRequested, this::setHoveredMapCell
        );
        addChild(influenceMap);

        if (!payload.hasOrganization()) {
            addChild(new GEText(frame, 421, 95, 188, 32,
                    Component.translatable("gui.guildengine.territory.join_to_manage"),
                    GuildEngineTheme.TEXT_MUTED, 0.82f));
            return;
        }

        GEButton getStandard = new GEButton(
                frame,
                421,
                78,
                195,
                18,
                Component.translatable(getStandardButtonKey()),
                () -> ClientPacketDistributor.sendToServer(
                        DashboardActionPayload.requestTerritoryStandard()
                )
        );

        getStandard.setDisabled(!canRequestTerritoryStandard());
        addChild(getStandard);

        addChild(new GEText(frame, 421, 101, 195, 10,
                Component.translatable(
                        "gui.guildengine.territory.your_standards",
                        payload.territoryAnchors().size(), payload.maximumTerritoryFlags()
                ),
                GuildEngineTheme.TEXT_MUTED, 0.76f));

        addChild(new ScrollableTerritoryAnchorList(
                frame, 421, 113, 195, 69, payload, selectedAnchorId, this::selectAnchor));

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
        rebuildLocationCard();
        rebuildDetailCard();
    }

    private void setHoveredMapCell(OrganizationDashboardPayload.TerritoryMapChunkView cell) {
        if (sameHoveredCell(hoveredMapCell, cell)) {
            return;
        }
        hoveredMapCell = cell;
        rebuildLocationCard();
    }

    private boolean sameHoveredCell(
            OrganizationDashboardPayload.TerritoryMapChunkView left,
            OrganizationDashboardPayload.TerritoryMapChunkView right
    ) {
        if (left == right) {
            return true;
        }
        if (left == null || right == null) {
            return false;
        }
        return left.chunkX() == right.chunkX() && left.chunkZ() == right.chunkZ();
    }

    private void rebuildLocationCard() {
        locationHost.removeChildren();

        GEPanel card = new GEPanel(frame, 421, 9, 195, 67,
                GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER);

        if (canShareCoordinates()) {
            card.addChild(new GEButton(frame, 139, 6, 47, 16,
                    Component.translatable("gui.guildengine.territory.share"), this::shareVisibleCoordinates));
        }

        if (hoveredMapCell != null) {
            buildMapCursorCard(card, hoveredMapCell);
            locationHost.addChild(card);
            return;
        }

        OrganizationDashboardPayload.TerritoryAnchorView selected = selectedAnchor();
        if (selected != null) {
            buildSelectedLocationCard(card, selected);
            locationHost.addChild(card);
            return;
        }

        buildCurrentLocationCard(card);
        locationHost.addChild(card);
    }

    private void buildMapCursorCard(GEPanel card, OrganizationDashboardPayload.TerritoryMapChunkView cell) {
        card.addChild(new GEText(frame, 9, 8, 128, 10,
                Component.translatable("gui.guildengine.territory.map_cursor"),
                GuildEngineTheme.TEXT_MUTED, 0.74f));
        card.addChild(new GEText(frame, 9, 24, 177, 11,
                Component.translatable("gui.guildengine.territory.map.chunk", cell.chunkX(), cell.chunkZ()),
                GuildEngineTheme.TEXT_PRIMARY, 0.78f));

        if ("NONE".equals(cell.relationshipId())) {
            card.addChild(new GEText(frame, 9, 39, 177, 10,
                    Component.translatable("gui.guildengine.territory.map.uninfluenced"),
                    GuildEngineTheme.TEXT_MUTED, 0.72f));
            card.addChild(new GEText(frame, 9, 52, 177, 10,
                    Component.translatable("gui.guildengine.territory.block_coordinates", blockX(cell), blockZ(cell)),
                    GuildEngineTheme.TEXT_MUTED, 0.67f));
            return;
        }

        card.addChild(new GEText(frame, 9, 38, 177, 10,
                Component.translatable(relationshipTranslationKey(cell.relationshipId())),
                relationColor(cell.relationshipId()), 0.72f));
        card.addChild(new GEText(frame, 9, 51, 177, 10,
                Component.translatable("gui.guildengine.territory.cursor_anchor", cell.anchorName(), cell.tier()),
                GuildEngineTheme.TEXT_MUTED, 0.66f));
    }

    private void buildSelectedLocationCard(GEPanel card, OrganizationDashboardPayload.TerritoryAnchorView selected) {
        card.addChild(new GEText(frame, 9, 8, 128, 10,
                Component.translatable("gui.guildengine.territory.selected_standard"),
                GuildEngineTheme.TEXT_MUTED, 0.74f));
        card.addChild(new GEText(frame, 9, 24, 177, 11,
                Component.literal(selected.displayName()), GuildEngineTheme.TEXT_PRIMARY, 0.78f));
        card.addChild(new GEText(frame, 9, 38, 177, 10,
                Component.translatable("gui.guildengine.territory.coordinates",
                        shortDimension(selected.dimensionId()), selected.x(), selected.z()),
                GuildEngineTheme.TEXT_MUTED, 0.68f));
        card.addChild(new GEText(frame, 9, 52, 177, 10,
                Component.translatable("gui.guildengine.territory.tier_chunks", selected.tier(), selected.coveredChunks()),
                GuildEngineTheme.JADE, 0.68f));
    }

    private void buildCurrentLocationCard(GEPanel card) {
        card.addChild(new GEText(frame, 9, 8, 128, 10,
                Component.translatable("gui.guildengine.territory.current_location"),
                GuildEngineTheme.TEXT_MUTED, 0.74f));

        if (!payload.hasCurrentTerritoryInfluence()) {
            card.addChild(new GEText(frame, 9, 28, 177, 24,
                    Component.translatable("gui.guildengine.territory.outside_influence"),
                    GuildEngineTheme.TEXT_PRIMARY, 0.82f));
            return;
        }

        OrganizationDashboardPayload.TerritoryInfluenceView influence = payload.currentTerritoryInfluence();
        card.addChild(new GEText(frame, 9, 24, 177, 11,
                Component.translatable(relationshipTranslationKey(influence.relationshipId())),
                relationColor(influence.relationshipId()), 0.78f));
        card.addChild(new GEText(frame, 9, 38, 177, 10,
                Component.literal(influence.organizationName()), GuildEngineTheme.TEXT_PRIMARY, 0.74f));
        card.addChild(new GEText(frame, 9, 52, 177, 10,
                Component.translatable("gui.guildengine.territory.anchor_distance",
                        influence.anchorName(), influence.tier(), influence.distanceBlocks()),
                GuildEngineTheme.TEXT_MUTED, 0.67f));
    }

    private OrganizationDashboardPayload.TerritoryAnchorView selectedAnchor() {
        return payload.territoryAnchors().stream()
                .filter(anchor -> anchor.anchorId().equals(selectedAnchorId))
                .findFirst()
                .orElse(null);
    }

    private boolean canRequestTerritoryStandard() {
        return payload.hasOrganization()
                && payload.viewerHasPermission(OrganizationPermission.CLAIM_TERRITORY)
                && payload.territoryAnchors().size() < payload.maximumTerritoryFlags();
    }

    private String getStandardButtonKey() {
        if (!payload.viewerHasPermission(OrganizationPermission.CLAIM_TERRITORY)) {
            return "gui.guildengine.territory.get_standard.no_permission";
        }

        if (payload.territoryAnchors().size() >= payload.maximumTerritoryFlags()) {
            return "gui.guildengine.territory.get_standard.limit";
        }

        return "gui.guildengine.territory.get_standard";
    }

    private boolean canShareCoordinates() {
        return payload.hasOrganization() && payload.featureEnabled(OrganizationDashboardPayload.FEATURE_CHAT);
    }

    private void shareVisibleCoordinates() {
        String message = coordinateShareMessage();
        if (!message.isBlank()) {
            ClientPacketDistributor.sendToServer(DashboardActionPayload.sendChatMessage(message));
        }
    }

    private String coordinateShareMessage() {
        if (hoveredMapCell != null) {
            int x = blockX(hoveredMapCell);
            int z = blockZ(hoveredMapCell);
            if (hoveredMapCell.anchorChunk() && !hoveredMapCell.anchorName().isBlank()) {
                return limitChatMessage("Atlas: " + hoveredMapCell.anchorName() + " at "
                        + shortDimension(payload.territoryMapDimensionId()) + " " + x + ", " + z);
            }
            return limitChatMessage("Atlas: " + shortDimension(payload.territoryMapDimensionId())
                    + " chunk " + hoveredMapCell.chunkX() + ", " + hoveredMapCell.chunkZ()
                    + " near " + x + ", " + z);
        }

        OrganizationDashboardPayload.TerritoryAnchorView selected = selectedAnchor();
        if (selected != null) {
            return limitChatMessage("Atlas: " + selected.displayName() + " at "
                    + shortDimension(selected.dimensionId()) + " " + selected.x() + ", " + selected.z());
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return "";
        }

        BlockPos position = minecraft.player.blockPosition();
        return limitChatMessage("Atlas: my location " + shortDimension(payload.territoryMapDimensionId())
                + " " + position.getX() + ", " + position.getY() + ", " + position.getZ());
    }

    private static String limitChatMessage(String message) {
        return message.length() <= 120 ? message : message.substring(0, 120);
    }

    private static int blockX(OrganizationDashboardPayload.TerritoryMapChunkView cell) {
        return (cell.chunkX() << 4) + 8;
    }

    private static int blockZ(OrganizationDashboardPayload.TerritoryMapChunkView cell) {
        return (cell.chunkZ() << 4) + 8;
    }

    private void rebuildDetailCard() {
        detailHost.removeChildren();
        GEPanel card = new GEPanel(frame, 421, 188, 195, 55,
                GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER);

        OrganizationDashboardPayload.TerritoryAnchorView selected = payload.territoryAnchors().stream()
                .filter(anchor -> anchor.anchorId().equals(selectedAnchorId))
                .findFirst()
                .orElse(null);

        if (selected == null) {
            card.addChild(new GEText(frame, 10, 12, 174, 25,
                    Component.translatable(payload.territoryAnchors().isEmpty()
                            ? "gui.guildengine.territory.place_flag"
                            : "gui.guildengine.territory.select_standard"),
                    GuildEngineTheme.TEXT_MUTED, 0.78f));
            detailHost.addChild(card);
            return;
        }

        card.addChild(new GEText(frame, 9, 7, 178, 11,
                Component.literal(selected.displayName()), GuildEngineTheme.TEXT_PRIMARY, 0.84f));
        card.addChild(new GEText(frame, 9, 20, 177, 10,
                Component.translatable("gui.guildengine.territory.coordinates",
                        shortDimension(selected.dimensionId()), selected.x(), selected.z()),
                GuildEngineTheme.TEXT_MUTED, 0.68f));
        card.addChild(new GEText(frame, 9, 31, 177, 10,
                Component.translatable("gui.guildengine.territory.tier_chunks", selected.tier(), selected.coveredChunks()),
                GuildEngineTheme.JADE, 0.72f));

        boolean mayManage = payload.viewerHasPermission(OrganizationPermission.CLAIM_TERRITORY);
        GEButton rename = new GEButton(frame, 9, 35, 82, 16,
                Component.translatable("gui.guildengine.rename"), () -> renameRequested.accept(selected));
        rename.setDisabled(!mayManage);
        card.addChild(rename);

        GEButton upgrade = new GEButton(frame, 101, 35, 85, 16,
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
