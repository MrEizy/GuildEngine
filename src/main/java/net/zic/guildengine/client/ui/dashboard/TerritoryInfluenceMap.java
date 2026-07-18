package net.zic.guildengine.client.ui.dashboard;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.lucent.easygui.gui.events.EasyEvents;
import net.lucent.easygui.gui.events.type.EasyEvent;
import net.lucent.easygui.gui.events.type.EasyMouseEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.TerritoryAtlasTerrainCache;
import net.zic.guildengine.client.ui.TerritoryMapDimensionViewCache;
import net.zic.guildengine.client.ui.TerritoryMapViewState;
import net.zic.guildengine.client.ui.map.TerritoryMapCanvas;
import net.zic.guildengine.client.ui.map.TerritoryMapColors;
import net.zic.guildengine.client.ui.map.TerritoryMapLayerType;
import net.zic.guildengine.client.ui.map.TerritoryMapMode;
import net.zic.guildengine.client.ui.map.TerritoryMapPerformanceTracker;
import net.zic.guildengine.client.ui.map.TerritoryMapQuality;
import net.zic.guildengine.client.ui.map.TerritoryMapSidebarTab;
import net.zic.guildengine.client.ui.map.TerritoryMapViewport;
import net.zic.guildengine.client.ui.map.TerritoryMapZoom;
import net.zic.guildengine.client.ui.map.tile.TerritoryMapTileCache;
import net.zic.guildengine.client.ui.widgets.GEButton;
import net.zic.guildengine.client.ui.widgets.GEPanel;
import net.zic.guildengine.client.ui.widgets.GEText;
import net.zic.guildengine.config.ClientConfig;
import net.zic.guildengine.network.payload.DashboardActionPayload;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import net.zic.guildengine.organization.OrganizationPermission;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public final class TerritoryInfluenceMap extends GEPanel {

    private static final int MAP_MARGIN = 4;
    private static final int TAB_WIDTH = 58;
    private static final int DRAWER_WIDTH = 184;
    private static final int TOOLTIP_WIDTH = 220;
    private static final int TOOLTIP_HEIGHT = 57;
    private static final int CONTROL_WIDTH = 252;
    private static final int CONTROL_HEIGHT = 24;
    private static TerritoryMapSidebarTab rememberedSidebar = TerritoryMapSidebarTab.NONE;

    private final UIFrame frame;
    private final OrganizationDashboardPayload payload;
    private final Consumer<String> selectedAnchorChanged;
    private final Consumer<TerritoryMapViewState> mapViewRequested;
    private final Consumer<OrganizationDashboardPayload.TerritoryAnchorView> renameRequested;
    private final TerritoryMapCanvas mapCanvas;
    private final RenderableElement drawerHost;
    private final RenderableElement tooltipHost;
    private final Map<TerritoryMapSidebarTab, GEButton> tabButtons = new EnumMap<>(TerritoryMapSidebarTab.class);
    private final Map<TerritoryMapMode, GEButton> presetButtons = new EnumMap<>(TerritoryMapMode.class);
    private final Map<TerritoryMapLayerType, GEButton> layerButtons = new EnumMap<>(TerritoryMapLayerType.class);
    private final int canvasLeft;
    private final int canvasTop;
    private final int canvasWidth;
    private final int canvasHeight;
    private final int tabLeft;
    private final int drawerLeft;
    private final int controlTop;
    private final GEButton zoomInButton;
    private final GEButton zoomOutButton;
    private final GEText zoomLabel;

    private TerritoryMapViewState viewState;
    private TerritoryMapSidebarTab activeSidebar;
    private String selectedAnchorId;
    private boolean draggingMap;
    private boolean draggedBeyondClickThreshold;
    private int dragStartLocalX;
    private int dragStartLocalY;
    private int dragOffsetX;
    private int dragOffsetY;
    private long lastHoveredCellKey = Long.MIN_VALUE;
    private long selectedCellKey = Long.MIN_VALUE;
    private int cursorLocalX = Integer.MIN_VALUE;
    private int cursorLocalY = Integer.MIN_VALUE;
    private boolean pendingZoomRequest;
    private boolean tooltipVisible;
    private long lastZoomInputNanos;
    private GEButton addWaypointButton;
    private GEButton removeWaypointButton;
    private GEText overviewPrimary;
    private GEText overviewSecondary;
    private GEText overviewDetail;
    private GEText overviewStats;

    public TerritoryInfluenceMap(
            UIFrame frame,
            int x,
            int y,
            int width,
            int height,
            OrganizationDashboardPayload payload,
            String selectedAnchorId,
            TerritoryMapViewState viewState,
            Consumer<String> selectedAnchorChanged,
            Consumer<TerritoryMapViewState> mapViewRequested,
            Consumer<OrganizationDashboardPayload.TerritoryAnchorView> renameRequested
    ) {
        super(frame, x, y, width, height, GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER);

        this.frame = frame;
        this.payload = payload;
        this.selectedAnchorId = selectedAnchorId == null ? "" : selectedAnchorId;
        this.selectedAnchorChanged = selectedAnchorChanged;
        this.mapViewRequested = mapViewRequested;
        this.renameRequested = renameRequested;
        this.canvasLeft = MAP_MARGIN;
        this.canvasTop = MAP_MARGIN;
        this.canvasWidth = width - MAP_MARGIN * 2;
        this.canvasHeight = height - MAP_MARGIN * 2;
        this.tabLeft = width - TAB_WIDTH - 8;
        this.drawerLeft = tabLeft - DRAWER_WIDTH - 4;
        this.controlTop = height - CONTROL_HEIGHT - 9;

        int initialZoom = viewState == null
                ? TerritoryMapZoom.levelForRadius(payload.territoryMapRadius())
                : viewState.zoomLevel();
        initialZoom = Math.min(initialZoom, maximumZoomLevel());
        this.viewState = new TerritoryMapViewState(
                payload.territoryMapDimensionId(),
                payload.territoryMapCenterChunkX(),
                payload.territoryMapCenterChunkZ(),
                payload.territoryMapRadius(),
                initialZoom,
                viewState == null || viewState.followingPlayer(),
                viewState == null ? TerritoryMapMode.POLITICAL.id() : viewState.modeId(),
                viewState == null || viewState.showWaypoints(),
                viewState == null || viewState.showPois(),
                Math.max(payload.territoryMapRequestId(), viewState == null ? 0L : viewState.requestId())
        );
        TerritoryMapDimensionViewCache.remember(this.viewState);

        mapCanvas = new TerritoryMapCanvas(
                frame,
                canvasLeft,
                canvasTop,
                canvasWidth,
                canvasHeight,
                payload,
                this.viewState,
                this.selectedAnchorId
        );
        addChild(mapCanvas);

        tooltipHost = new RenderableElement(frame, 0, 0);
        drawerHost = new RenderableElement(frame, 0, 0);
        addChild(tooltipHost);
        addChild(drawerHost);

        addDimensionOverlay();
        GEPanel controls = new GEPanel(
                frame,
                8,
                controlTop,
                CONTROL_WIDTH,
                CONTROL_HEIGHT,
                0xE0151512,
                GuildEngineTheme.BORDER
        );
        zoomInButton = new GEButton(frame, 4, 4, 22, 16,
                Component.translatable("gui.guildengine.control.increase"), this::zoomIn);
        zoomOutButton = new GEButton(frame, 29, 4, 22, 16,
                Component.translatable("gui.guildengine.control.decrease"), this::zoomOut);
        zoomLabel = new GEText(frame, 54, 7, 70, 10,
                Component.translatable(TerritoryMapZoom.translationKey(this.viewState.zoomLevel())),
                GuildEngineTheme.GOLD, 0.62f).centered();
        controls.addChild(zoomInButton);
        controls.addChild(zoomOutButton);
        controls.addChild(zoomLabel);
        controls.addChild(new GEButton(frame, 128, 4, 22, 16,
                Component.translatable("gui.guildengine.control.left"), () -> pan(-1, 0)));
        controls.addChild(new GEButton(frame, 152, 4, 22, 16,
                Component.translatable("gui.guildengine.control.up"), () -> pan(0, -1)));
        controls.addChild(new GEButton(frame, 176, 4, 26, 16,
                Component.translatable("gui.guildengine.territory.map.me"), this::centreOnPlayer));
        controls.addChild(new GEButton(frame, 204, 4, 20, 16,
                Component.translatable("gui.guildengine.control.down"), () -> pan(0, 1)));
        controls.addChild(new GEButton(frame, 226, 4, 22, 16,
                Component.translatable("gui.guildengine.control.right"), () -> pan(1, 0)));
        addChild(controls);

        addSidebarTabs();
        activeSidebar = rememberedSidebar;
        rebuildDrawer();
        refreshZoomControls();

        addEventListener(EasyEvents.GLOBAL_MOUSE_MOVE_EVENT, this::onMouseMoved);
        addEventListener(EasyEvents.GLOBAL_MOUSE_DOWN_EVENT, this::onMouseDown);
        addEventListener(EasyEvents.GLOBAL_MOUSE_DRAG_EVENT, this::onMouseDragged);
        addEventListener(EasyEvents.GLOBAL_MOUSE_UP_EVENT, this::onMouseUp);
        addEventListener(EasyEvents.GLOBAL_MOUSE_SCROLL_EVENT, this::onMouseScrolled);
    }

    public void setSelectedAnchorId(String selectedAnchorId) {
        this.selectedAnchorId = selectedAnchorId == null ? "" : selectedAnchorId;
        mapCanvas.setSelectedAnchorId(this.selectedAnchorId);
        if (activeSidebar == TerritoryMapSidebarTab.STANDARDS) {
            rebuildDrawer();
        }
    }

    @Override
    public void renderTick(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        flushPendingZoom();
        OrganizationDashboardPayload.TerritoryMapChunkView hovered = draggingMap || cursorOverInterface()
                ? null
                : hoveredCell();
        OrganizationDashboardPayload.TerritoryMapChunkView selected = selectedCell();
        mapCanvas.setHoveredChunk(hovered);
        mapCanvas.setSelectedChunk(selected);
        updateTooltip(hovered);
        updateWaypointButtons(selected);
        updateOverview(selected);
        refreshZoomControls();
    }

    private void addDimensionOverlay() {
        GEPanel panel = new GEPanel(frame, 8, 8, 166, 22, 0xE0151512, GuildEngineTheme.BORDER);
        GEButton previousDimension = new GEButton(frame, 4, 3, 22, 16,
                Component.translatable("gui.guildengine.control.left"), () -> switchDimension(-1));
        GEButton nextDimension = new GEButton(frame, 140, 3, 22, 16,
                Component.translatable("gui.guildengine.control.right"), () -> switchDimension(1));
        boolean singleDimension = payload.territoryMapAvailableDimensions().size() <= 1;
        previousDimension.setDisabled(singleDimension);
        nextDimension.setDisabled(singleDimension);
        panel.addChild(previousDimension);
        panel.addChild(new GEText(frame, 28, 6, 110, 10,
                shortDimension(payload.territoryMapDimensionId()), GuildEngineTheme.GOLD_MUTED, 0.66f).centered());
        panel.addChild(nextDimension);
        addChild(panel);
    }

    private void addSidebarTabs() {
        addSidebarTab(TerritoryMapSidebarTab.OVERVIEW, 8);
        addSidebarTab(TerritoryMapSidebarTab.LAYERS, 29);
        addSidebarTab(TerritoryMapSidebarTab.STANDARDS, 50);
    }

    private void addSidebarTab(TerritoryMapSidebarTab tab, int y) {
        GEButton button = new GEButton(
                frame,
                tabLeft,
                y,
                TAB_WIDTH,
                19,
                Component.translatable(tab.translationKey()),
                () -> toggleSidebar(tab)
        );
        tabButtons.put(tab, button);
        addChild(button);
    }

    private void toggleSidebar(TerritoryMapSidebarTab tab) {
        activeSidebar = activeSidebar == tab ? TerritoryMapSidebarTab.NONE : tab;
        rememberedSidebar = activeSidebar;
        rebuildDrawer();
    }

    private void rebuildDrawer() {
        drawerHost.removeChildren();
        presetButtons.clear();
        layerButtons.clear();
        addWaypointButton = null;
        removeWaypointButton = null;
        overviewPrimary = null;
        overviewSecondary = null;
        overviewDetail = null;
        overviewStats = null;
        for (Map.Entry<TerritoryMapSidebarTab, GEButton> entry : tabButtons.entrySet()) {
            entry.getValue().setSelected(entry.getKey() == activeSidebar);
        }
        if (activeSidebar == TerritoryMapSidebarTab.NONE) {
            return;
        }

        GEPanel drawer = new GEPanel(
                frame,
                drawerLeft,
                4,
                DRAWER_WIDTH,
                getHeight() - 8,
                0xF01B1914,
                GuildEngineTheme.BORDER_BRIGHT
        );
        drawer.addChild(new GEText(frame, 8, 8, DRAWER_WIDTH - 36, 10,
                Component.translatable(activeSidebar.translationKey()), GuildEngineTheme.GOLD, 0.76f));
        drawer.addChild(new GEButton(frame, DRAWER_WIDTH - 25, 4, 19, 16,
                Component.literal("×"), () -> toggleSidebar(activeSidebar)));

        switch (activeSidebar) {
            case OVERVIEW -> buildOverviewDrawer(drawer);
            case LAYERS -> buildLayersDrawer(drawer);
            case STANDARDS -> buildStandardsDrawer(drawer);
            case NONE -> {
            }
        }
        drawerHost.addChild(drawer);
    }

    private void buildOverviewDrawer(GEPanel drawer) {
        overviewPrimary = new GEText(frame, 8, 28, DRAWER_WIDTH - 16, 11,
                Component.translatable("gui.guildengine.territory.map.centre"),
                GuildEngineTheme.TEXT_PRIMARY, 0.74f);
        overviewSecondary = new GEText(frame, 8, 44, DRAWER_WIDTH - 16, 11,
                Component.empty(), GuildEngineTheme.TEXT_MUTED, 0.66f);
        overviewDetail = new GEText(frame, 8, 59, DRAWER_WIDTH - 16, 22,
                Component.translatable("gui.guildengine.territory.map.mouse_hint"),
                GuildEngineTheme.TEXT_MUTED, 0.62f);
        overviewStats = new GEText(frame, 8, 88, DRAWER_WIDTH - 16, 22,
                Component.empty(), GuildEngineTheme.GOLD_MUTED, 0.58f);
        drawer.addChild(overviewPrimary);
        drawer.addChild(overviewSecondary);
        drawer.addChild(overviewDetail);
        drawer.addChild(overviewStats);

        GEButton share = new GEButton(frame, 8, 118, DRAWER_WIDTH - 16, 17,
                Component.translatable("gui.guildengine.territory.share"), this::shareVisibleCoordinates);
        share.setDisabled(!canShareCoordinates());
        drawer.addChild(share);

        addWaypointButton = new GEButton(frame, 8, 141, 80, 17,
                Component.translatable("gui.guildengine.territory.map.add_waypoint"), this::createWaypoint);
        removeWaypointButton = new GEButton(frame, 94, 141, 82, 17,
                Component.translatable("gui.guildengine.territory.map.remove_waypoint"), this::removeWaypoint);
        drawer.addChild(addWaypointButton);
        drawer.addChild(removeWaypointButton);

        drawer.addChild(new GEButton(frame, 8, 164, DRAWER_WIDTH - 16, 17,
                Component.translatable("gui.guildengine.territory.map.flag"), this::centreOnSelectedFlag));
        updateOverview(selectedCell());
        updateWaypointButtons(selectedCell());
    }

    private void buildLayersDrawer(GEPanel drawer) {
        addPresetButton(drawer, TerritoryMapMode.TERRAIN, 8, 26);
        addPresetButton(drawer, TerritoryMapMode.POLITICAL, 94, 26);
        addPresetButton(drawer, TerritoryMapMode.INFLUENCE, 8, 47);
        addPresetButton(drawer, TerritoryMapMode.STANDARDS, 94, 47);

        TerritoryMapLayerType[] layers = TerritoryMapLayerType.values();
        for (int index = 0; index < layers.length; index++) {
            int column = index % 2;
            int row = index / 2;
            TerritoryMapLayerType layer = layers[index];
            GEButton button = new GEButton(
                    frame,
                    column == 0 ? 8 : 94,
                    73 + row * 20,
                    82,
                    17,
                    Component.translatable(layer.translationKey()),
                    () -> toggleLayer(layer)
            );
            button.setSelected(mapCanvas.context().layerEnabled(layer));
            layerButtons.put(layer, button);
            drawer.addChild(button);
        }

        drawer.addChild(new GEButton(frame, 8, 178, DRAWER_WIDTH - 16, 18,
                qualityLabel(), this::cycleQuality));
        TerritoryMapTileCache.Snapshot cache = TerritoryMapTileCache.snapshot();
        drawer.addChild(new GEText(frame, 8, 202, DRAWER_WIDTH - 16, 20,
                Component.translatable(
                        "gui.guildengine.territory.map.cache_stats",
                        cache.tiles(),
                        cache.maximumTiles(),
                        Math.round(cache.hitRate())
                ), GuildEngineTheme.TEXT_MUTED, 0.57f));
        refreshPresetButtons();
    }

    private void addPresetButton(GEPanel drawer, TerritoryMapMode mode, int x, int y) {
        GEButton button = new GEButton(
                frame,
                x,
                y,
                82,
                17,
                Component.translatable(mode.translationKey()),
                () -> setModePreset(mode)
        );
        presetButtons.put(mode, button);
        drawer.addChild(button);
    }

    private void buildStandardsDrawer(GEPanel drawer) {
        if (!payload.hasOrganization()) {
            drawer.addChild(new GEText(frame, 8, 34, DRAWER_WIDTH - 16, 36,
                    Component.translatable("gui.guildengine.territory.join_to_manage"),
                    GuildEngineTheme.TEXT_MUTED, 0.72f));
            return;
        }

        GEButton getStandard = new GEButton(
                frame,
                8,
                25,
                DRAWER_WIDTH - 16,
                18,
                Component.translatable(getStandardButtonKey()),
                () -> ClientPacketDistributor.sendToServer(DashboardActionPayload.requestTerritoryStandard())
        );
        getStandard.setDisabled(!canRequestTerritoryStandard());
        drawer.addChild(getStandard);
        drawer.addChild(new GEText(frame, 8, 48, DRAWER_WIDTH - 16, 10,
                Component.translatable(
                        "gui.guildengine.territory.your_standards",
                        payload.territoryAnchors().size(),
                        payload.maximumTerritoryFlags()
                ), GuildEngineTheme.TEXT_MUTED, 0.62f));
        drawer.addChild(new ScrollableTerritoryAnchorList(
                frame,
                8,
                60,
                DRAWER_WIDTH - 16,
                82,
                payload,
                selectedAnchorId,
                this::selectAnchor
        ));

        OrganizationDashboardPayload.TerritoryAnchorView selected = selectedOwnedAnchor();
        if (selected == null) {
            drawer.addChild(new GEText(frame, 8, 153, DRAWER_WIDTH - 16, 28,
                    Component.translatable(payload.territoryAnchors().isEmpty()
                            ? "gui.guildengine.territory.place_flag"
                            : "gui.guildengine.territory.select_standard"),
                    GuildEngineTheme.TEXT_MUTED, 0.68f));
            return;
        }

        drawer.addChild(new GEText(frame, 8, 150, DRAWER_WIDTH - 16, 11,
                Component.literal(selected.displayName()), GuildEngineTheme.TEXT_PRIMARY, 0.72f));
        drawer.addChild(new GEText(frame, 8, 164, DRAWER_WIDTH - 16, 10,
                Component.translatable("gui.guildengine.territory.coordinates",
                        shortDimension(selected.dimensionId()), selected.x(), selected.z()),
                GuildEngineTheme.TEXT_MUTED, 0.58f));
        drawer.addChild(new GEText(frame, 8, 177, DRAWER_WIDTH - 16, 10,
                Component.translatable("gui.guildengine.territory.tier_chunks",
                        selected.tier(), selected.coveredChunks()),
                GuildEngineTheme.JADE, 0.60f));

        boolean mayManage = payload.viewerHasPermission(OrganizationPermission.CLAIM_TERRITORY);
        GEButton focus = new GEButton(frame, 8, 194, 52, 17,
                Component.translatable("gui.guildengine.territory.map.focus"), this::centreOnSelectedFlag);
        GEButton rename = new GEButton(frame, 64, 194, 52, 17,
                Component.translatable("gui.guildengine.rename"), () -> renameRequested.accept(selected));
        GEButton upgrade = new GEButton(frame, 120, 194, 56, 17,
                Component.translatable(selected.tier() >= 4
                        ? "gui.guildengine.territory.max_tier"
                        : "gui.guildengine.territory.upgrade"),
                () -> ClientPacketDistributor.sendToServer(
                        DashboardActionPayload.upgradeTerritoryAnchor(selected.anchorId())
                ));
        rename.setDisabled(!mayManage);
        upgrade.setDisabled(!mayManage || selected.tier() >= 4);
        drawer.addChild(focus);
        drawer.addChild(rename);
        drawer.addChild(upgrade);
    }

    private void updateTooltip(OrganizationDashboardPayload.TerritoryMapChunkView hovered) {
        int blockX = hovered == null ? 0 : hoveredBlockX();
        int blockZ = hovered == null ? 0 : hoveredBlockZ();
        long key = hovered == null ? Long.MIN_VALUE + 1 : chunkKey(blockX, blockZ);
        if (key == lastHoveredCellKey) {
            return;
        }
        lastHoveredCellKey = key;
        tooltipHost.removeChildren();
        tooltipVisible = hovered != null;
        if (hovered == null) {
            return;
        }

        GEPanel tooltip = new GEPanel(
                frame,
                8,
                34,
                TOOLTIP_WIDTH,
                TOOLTIP_HEIGHT,
                0xEA151512,
                GuildEngineTheme.BORDER
        );
        tooltip.addChild(new GEText(frame, 7, 6, TOOLTIP_WIDTH - 14, 10,
                Component.translatable(
                        "gui.guildengine.territory.map.block_coordinates",
                        blockX,
                        blockZ
                ), GuildEngineTheme.TEXT_PRIMARY, 0.68f));
        tooltip.addChild(new GEText(frame, 7, 19, TOOLTIP_WIDTH - 14, 10,
                Component.translatable(
                        "gui.guildengine.territory.map.chunk_local_coordinates",
                        hovered.chunkX(),
                        hovered.chunkZ(),
                        Math.floorMod(blockX, 16),
                        Math.floorMod(blockZ, 16)
                ), GuildEngineTheme.GOLD_MUTED, 0.54f));
        tooltip.addChild(new GEText(frame, 7, 32, TOOLTIP_WIDTH - 14, 10,
                tooltipOwner(hovered), tooltipOwnerColor(hovered), 0.62f));
        tooltip.addChild(new GEText(frame, 7, 44, TOOLTIP_WIDTH - 14, 10,
                tooltipInfluence(hovered), hovered.contested()
                        ? GuildEngineTheme.GOLD
                        : GuildEngineTheme.TEXT_MUTED, 0.58f));
        tooltipHost.addChild(tooltip);
    }

    private Component tooltipOwner(OrganizationDashboardPayload.TerritoryMapChunkView chunk) {
        OrganizationDashboardPayload.TerritoryMapWaypointView waypoint = waypointAt(chunk);
        if (viewState.showWaypoints() && waypoint != null) {
            return Component.literal(waypoint.displayName());
        }
        OrganizationDashboardPayload.TerritoryMapPoiView poi = poiAt(chunk);
        if (viewState.showPois() && poi != null) {
            return Component.literal(poi.label());
        }
        if (!chunk.explored()) {
            return Component.translatable("gui.guildengine.territory.map.unexplored");
        }
        if ("NONE".equals(chunk.relationshipId())) {
            return Component.translatable("gui.guildengine.territory.map.uninfluenced");
        }
        return Component.translatable(
                "gui.guildengine.territory.map.relationship",
                Component.translatable(relationTranslationKey(chunk.relationshipId())),
                chunk.organizationName()
        );
    }

    private int tooltipOwnerColor(OrganizationDashboardPayload.TerritoryMapChunkView chunk) {
        OrganizationDashboardPayload.TerritoryMapWaypointView waypoint = waypointAt(chunk);
        if (viewState.showWaypoints() && waypoint != null) {
            return TerritoryMapColors.opaque(waypoint.color());
        }
        OrganizationDashboardPayload.TerritoryMapPoiView poi = poiAt(chunk);
        if (viewState.showPois() && poi != null) {
            return TerritoryMapColors.opaque(poi.color());
        }
        return TerritoryMapColors.relationColor(chunk.relationshipId());
    }

    private Component tooltipInfluence(OrganizationDashboardPayload.TerritoryMapChunkView chunk) {
        if (!chunk.explored()) {
            return Component.translatable("gui.guildengine.territory.map.unexplored_detail");
        }
        if (chunk.anchorChunk()) {
            return Component.translatable("gui.guildengine.territory.map.anchor", chunk.anchorName(), chunk.tier());
        }
        if ("NONE".equals(chunk.relationshipId())) {
            TerritoryAtlasTerrainCache.Terrain terrain = TerritoryAtlasTerrainCache.resolve(
                    payload.territoryMapDimensionId(),
                    chunk
            );
            return terrain.loaded() || !terrain.blockId().isBlank()
                    ? Component.translatable("gui.guildengine.territory.map.surface",
                    shortBlockId(terrain.blockId()), terrain.height())
                    : Component.translatable("gui.guildengine.territory.map.unloaded_surface");
        }
        return Component.translatable(
                chunk.contested()
                        ? "gui.guildengine.territory.map.contested_tooltip"
                        : "gui.guildengine.territory.map.influence_tooltip",
                Math.round(chunk.influenceStrength() / 10.0F),
                chunk.influenceCount()
        );
    }

    private void updateOverview(OrganizationDashboardPayload.TerritoryMapChunkView selected) {
        if (overviewPrimary == null) {
            return;
        }
        if (selected == null) {
            overviewPrimary.setText(Component.translatable("gui.guildengine.territory.map.centre"));
            overviewSecondary.setText(Component.translatable(
                    "gui.guildengine.territory.map.chunk",
                    viewState.centerChunkX(),
                    viewState.centerChunkZ()
            ));
            overviewDetail.setText(Component.translatable(
                    "gui.guildengine.territory.map.view",
                    Component.translatable(TerritoryMapMode.fromId(viewState.modeId()).translationKey())
            ));
        } else {
            overviewPrimary.setText(Component.translatable(
                    "gui.guildengine.territory.map.chunk",
                    selected.chunkX(),
                    selected.chunkZ()
            ));
            overviewSecondary.setText(tooltipOwner(selected));
            overviewSecondary.setTextColor(tooltipOwnerColor(selected));
            overviewDetail.setText(tooltipInfluence(selected));
        }
        TerritoryMapTileCache.Snapshot cache = TerritoryMapTileCache.snapshot();
        TerritoryMapPerformanceTracker.Snapshot performance = TerritoryMapPerformanceTracker.snapshot();
        overviewStats.setText(Component.translatable(
                "gui.guildengine.territory.map.overview_stats",
                Math.round(mapCanvas.viewport().pixelsPerChunk()),
                TerritoryMapZoom.preferredSamples(viewState.zoomLevel()),
                cache.tiles(),
                Math.round(performance.averageMilliseconds() * 100.0D) / 100.0D
        ));
    }

    private void updateWaypointButtons(OrganizationDashboardPayload.TerritoryMapChunkView selected) {
        if (addWaypointButton == null || removeWaypointButton == null) {
            return;
        }
        OrganizationDashboardPayload.TerritoryMapWaypointView waypoint = waypointAt(selected);
        boolean currentDimension = payload.territoryMapDimensionId().equals(payload.territoryMapPlayerDimensionId());
        addWaypointButton.setDisabled(selected == null || !selected.explored() || waypoint != null || !currentDimension);
        removeWaypointButton.setDisabled(!currentDimension || !viewState.showWaypoints() || waypoint == null);
    }

    private void setModePreset(TerritoryMapMode mode) {
        mapCanvas.applyPreset(mode);
        viewState = viewState.withMode(mode.id())
                .withWaypoints(mapCanvas.context().showWaypoints())
                .withPois(mapCanvas.context().showPois());
        mapViewRequested.accept(viewState);
        rebuildDrawer();
    }

    private void toggleLayer(TerritoryMapLayerType layer) {
        boolean enabled = !mapCanvas.context().layerEnabled(layer);
        mapCanvas.setLayerEnabled(layer, enabled);
        viewState = viewState.withMode(TerritoryMapMode.CUSTOM.id());
        mapCanvas.setMode(TerritoryMapMode.CUSTOM);
        if (layer == TerritoryMapLayerType.WAYPOINTS) {
            viewState = viewState.withWaypoints(enabled);
        }
        if (layer == TerritoryMapLayerType.POIS) {
            viewState = viewState.withPois(enabled);
        }
        mapViewRequested.accept(viewState);
        rebuildDrawer();
    }

    private void refreshPresetButtons() {
        TerritoryMapMode selected = TerritoryMapMode.fromId(viewState.modeId());
        for (Map.Entry<TerritoryMapMode, GEButton> entry : presetButtons.entrySet()) {
            entry.getValue().setSelected(entry.getKey() == selected);
        }
    }

    private void cycleQuality() {
        TerritoryMapQuality next = ClientConfig.TERRITORY_MAP_QUALITY.get().next();
        ClientConfig.TERRITORY_MAP_QUALITY.set(next);
        ClientConfig.savePreferences();
        TerritoryMapTileCache.trimToLimit();
        int maximumZoom = maximumZoomLevel();
        if (viewState.zoomLevel() > maximumZoom) {
            applyZoomLevel(maximumZoom, false);
            flushZoomImmediately();
        }
        rebuildDrawer();
    }

    private Component qualityLabel() {
        return Component.translatable(
                "gui.guildengine.territory.map.quality",
                Component.translatable(ClientConfig.TERRITORY_MAP_QUALITY.get().translationKey())
        );
    }

    private void selectAnchor(String anchorId) {
        selectedAnchorId = anchorId == null ? "" : anchorId;
        selectedAnchorChanged.accept(selectedAnchorId);
        mapCanvas.setSelectedAnchorId(selectedAnchorId);
        if (activeSidebar == TerritoryMapSidebarTab.STANDARDS) {
            rebuildDrawer();
        }
    }

    private void createWaypoint() {
        OrganizationDashboardPayload.TerritoryMapChunkView selected = selectedCell();
        if (selected == null
                || !selected.explored()
                || waypointAt(selected) != null
                || !payload.territoryMapDimensionId().equals(payload.territoryMapPlayerDimensionId())) {
            return;
        }

        TerritoryAtlasTerrainCache.Terrain terrain = TerritoryAtlasTerrainCache.resolve(
                payload.territoryMapDimensionId(),
                selected
        );
        Minecraft minecraft = Minecraft.getInstance();
        int fallbackY = minecraft.player == null ? 64 : minecraft.player.blockPosition().getY();
        int y = terrain.loaded() || !terrain.blockId().isBlank() ? terrain.height() : fallbackY;

        ClientPacketDistributor.sendToServer(DashboardActionPayload.createTerritoryWaypoint(
                (selected.chunkX() << 4) + 8,
                y,
                (selected.chunkZ() << 4) + 8,
                viewState.centerChunkX(),
                viewState.centerChunkZ(),
                viewState.radius()
        ));
    }

    private void removeWaypoint() {
        OrganizationDashboardPayload.TerritoryMapWaypointView waypoint = waypointAt(selectedCell());
        if (waypoint == null) {
            return;
        }

        ClientPacketDistributor.sendToServer(DashboardActionPayload.deleteTerritoryWaypoint(
                waypoint.waypointId(),
                viewState.centerChunkX(),
                viewState.centerChunkZ(),
                viewState.radius()
        ));
    }

    private void onMouseMoved(EasyEvent event) {
        if (event instanceof EasyMouseEvent mouseEvent) {
            updateCursor(mouseEvent);
        }
    }

    private void onMouseDown(EasyEvent event) {
        if (!(event instanceof EasyMouseEvent mouseEvent)) {
            return;
        }

        updateCursor(mouseEvent);
        if (!cursorInsideMap() || cursorOverInterface()) {
            return;
        }

        pendingZoomRequest = false;
        draggingMap = true;
        draggedBeyondClickThreshold = false;
        dragStartLocalX = cursorLocalX;
        dragStartLocalY = cursorLocalY;
        dragOffsetX = 0;
        dragOffsetY = 0;
        mapCanvas.setCenter(viewState.centerChunkX(), viewState.centerChunkZ());
    }

    private void onMouseDragged(EasyEvent event) {
        if (!draggingMap || !(event instanceof EasyMouseEvent mouseEvent)) {
            return;
        }

        updateCursor(mouseEvent);
        dragOffsetX = clampDragOffset(cursorLocalX - dragStartLocalX, canvasWidth);
        dragOffsetY = clampDragOffset(cursorLocalY - dragStartLocalY, canvasHeight);
        if (Math.abs(dragOffsetX) > 3 || Math.abs(dragOffsetY) > 3) {
            draggedBeyondClickThreshold = true;
        }
        mapCanvas.setDragOffset(dragOffsetX, dragOffsetY);
    }

    private void onMouseUp(EasyEvent event) {
        if (!draggingMap) {
            return;
        }

        if (event instanceof EasyMouseEvent mouseEvent) {
            updateCursor(mouseEvent);
            dragOffsetX = clampDragOffset(cursorLocalX - dragStartLocalX, canvasWidth);
            dragOffsetY = clampDragOffset(cursorLocalY - dragStartLocalY, canvasHeight);
        }

        boolean shouldSelect = !draggedBeyondClickThreshold;
        TerritoryMapViewport viewport = mapCanvas.viewport();
        int targetX = viewport.previewCenterChunkX()
                + (int) Math.round(-viewport.dragOffsetX() / Math.max(1.0D, viewport.pixelsPerChunk()));
        int targetZ = viewport.previewCenterChunkZ()
                + (int) Math.round(-viewport.dragOffsetY() / Math.max(1.0D, viewport.pixelsPerChunk()));
        draggingMap = false;
        dragOffsetX = 0;
        dragOffsetY = 0;

        if (targetX != viewState.centerChunkX() || targetZ != viewState.centerChunkZ()) {
            request(
                    viewState.dimensionId(),
                    targetX,
                    targetZ,
                    viewState.radius(),
                    viewState.zoomLevel(),
                    false
            );
            return;
        }

        mapCanvas.setDragOffset(0, 0);
        if (shouldSelect && event instanceof EasyMouseEvent) {
            OrganizationDashboardPayload.TerritoryMapChunkView hovered = hoveredCell();
            if (hovered != null) {
                selectedCellKey = chunkKey(hovered.chunkX(), hovered.chunkZ());
                selectCellAnchor(hovered);
                if (activeSidebar == TerritoryMapSidebarTab.OVERVIEW) {
                    updateOverview(hovered);
                }
            }
        }
    }

    private void onMouseScrolled(EasyEvent event) {
        if (!(event instanceof EasyMouseEvent mouseEvent)) {
            return;
        }

        updateCursor(mouseEvent);
        if (draggingMap || !cursorInsideMap() || cursorOverInterface()) {
            return;
        }

        if (mouseEvent.getScrollY() > 0.0D) {
            applyZoomLevel(viewState.zoomLevel() - 1, true);
        } else if (mouseEvent.getScrollY() < 0.0D) {
            applyZoomLevel(viewState.zoomLevel() + 1, true);
        }
    }

    private void zoomIn() {
        applyZoomLevel(viewState.zoomLevel() - 1, true);
    }

    private void zoomOut() {
        applyZoomLevel(viewState.zoomLevel() + 1, true);
    }

    private void applyZoomLevel(int requestedLevel, boolean debounce) {
        int newLevel = Math.max(TerritoryMapZoom.minimumLevel(), Math.min(maximumZoomLevel(), requestedLevel));
        if (newLevel == viewState.zoomLevel()) {
            return;
        }

        TerritoryMapViewport viewport = mapCanvas.viewport();
        double worldChunkX = viewState.centerChunkX() + 0.5D;
        double worldChunkZ = viewState.centerChunkZ() + 0.5D;
        double cursorX = canvasWidth / 2.0D;
        double cursorY = canvasHeight / 2.0D;
        if (cursorInsideMap() && !cursorOverInterface()) {
            cursorX = cursorLocalX - canvasLeft;
            cursorY = cursorLocalY - canvasTop;
            worldChunkX = viewport.chunkCoordinateXAtPixel(cursorX);
            worldChunkZ = viewport.chunkCoordinateZAtPixel(cursorY);
        }

        double newPixels = TerritoryMapZoom.pixelsPerChunk(newLevel);
        int centerX = (int) Math.round(worldChunkX - 0.5D - (cursorX - canvasWidth / 2.0D) / newPixels);
        int centerZ = (int) Math.round(worldChunkZ - 0.5D - (cursorY - canvasHeight / 2.0D) / newPixels);
        int radius = TerritoryMapZoom.radiusFor(canvasWidth, canvasHeight, newLevel, effectiveMaximumRadius());
        viewState = new TerritoryMapViewState(
                viewState.dimensionId(),
                centerX,
                centerZ,
                radius,
                newLevel,
                false,
                viewState.modeId(),
                viewState.showWaypoints(),
                viewState.showPois(),
                viewState.requestId()
        );
        mapCanvas.setCenter(centerX, centerZ);
        mapCanvas.setZoomLevel(newLevel);
        TerritoryMapDimensionViewCache.remember(viewState);
        pendingZoomRequest = true;
        lastZoomInputNanos = debounce ? System.nanoTime() : 0L;
        refreshZoomControls();
    }

    private void flushPendingZoom() {
        if (!pendingZoomRequest || System.nanoTime() - lastZoomInputNanos < 150_000_000L) {
            return;
        }
        flushZoomImmediately();
    }

    private void flushZoomImmediately() {
        if (!pendingZoomRequest) {
            return;
        }
        pendingZoomRequest = false;
        mapViewRequested.accept(viewState);
    }

    private void refreshZoomControls() {
        zoomInButton.setDisabled(viewState.zoomLevel() <= TerritoryMapZoom.minimumLevel());
        zoomOutButton.setDisabled(viewState.zoomLevel() >= maximumZoomLevel());
        zoomLabel.setText(Component.translatable(TerritoryMapZoom.translationKey(viewState.zoomLevel())));
    }

    private void pan(int directionX, int directionZ) {
        int movement = Math.max(
                1,
                (int) Math.round(Math.min(canvasWidth, canvasHeight)
                        / Math.max(1.0D, mapCanvas.viewport().pixelsPerChunk())
                        * 0.35D)
        );
        request(
                viewState.dimensionId(),
                viewState.centerChunkX() + directionX * movement,
                viewState.centerChunkZ() + directionZ * movement,
                viewState.radius(),
                viewState.zoomLevel(),
                false
        );
    }

    private void centreOnPlayer() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        request(
                payload.territoryMapPlayerDimensionId(),
                minecraft.player.blockPosition().getX() >> 4,
                minecraft.player.blockPosition().getZ() >> 4,
                viewState.radius(),
                viewState.zoomLevel(),
                true
        );
    }

    private void centreOnSelectedFlag() {
        OrganizationDashboardPayload.TerritoryAnchorView anchor = selectedOwnedAnchor();
        if (anchor != null) {
            request(
                    anchor.dimensionId(),
                    anchor.x() >> 4,
                    anchor.z() >> 4,
                    viewState.radius(),
                    viewState.zoomLevel(),
                    false
            );
        }
    }

    private void switchDimension(int direction) {
        List<String> dimensions = payload.territoryMapAvailableDimensions();
        if (dimensions.size() <= 1) {
            return;
        }

        int currentIndex = dimensions.indexOf(viewState.dimensionId());
        if (currentIndex < 0) {
            currentIndex = 0;
        }
        String nextDimension = dimensions.get(Math.floorMod(currentIndex + direction, dimensions.size()));
        TerritoryMapDimensionViewCache.remember(viewState);

        boolean playerDimension = nextDimension.equals(payload.territoryMapPlayerDimensionId());
        int fallbackX = playerDimension ? payload.territoryMapPlayerBlockX() >> 4 : 0;
        int fallbackZ = playerDimension ? payload.territoryMapPlayerBlockZ() >> 4 : 0;
        OrganizationDashboardPayload.TerritoryAnchorView anchor = payload.territoryAnchors().stream()
                .filter(value -> value.dimensionId().equals(nextDimension))
                .findFirst()
                .orElse(null);
        if (!playerDimension && anchor != null) {
            fallbackX = anchor.x() >> 4;
            fallbackZ = anchor.z() >> 4;
        }

        TerritoryMapDimensionViewCache.Window window = TerritoryMapDimensionViewCache.resolve(
                nextDimension,
                fallbackX,
                fallbackZ,
                viewState.radius(),
                viewState.zoomLevel(),
                playerDimension
        );
        int zoomLevel = Math.min(window.zoomLevel(), maximumZoomLevel());
        int radius = TerritoryMapZoom.radiusFor(
                canvasWidth,
                canvasHeight,
                zoomLevel,
                effectiveMaximumRadius()
        );
        int centerX = window.centerChunkX();
        int centerZ = window.centerChunkZ();
        Minecraft minecraft = Minecraft.getInstance();
        if (playerDimension && window.followingPlayer() && minecraft.player != null) {
            centerX = minecraft.player.blockPosition().getX() >> 4;
            centerZ = minecraft.player.blockPosition().getZ() >> 4;
        }
        request(
                nextDimension,
                centerX,
                centerZ,
                radius,
                zoomLevel,
                playerDimension && window.followingPlayer()
        );
    }

    private void request(
            String dimensionId,
            int centerX,
            int centerZ,
            int radius,
            int zoomLevel,
            boolean followingPlayer
    ) {
        pendingZoomRequest = false;
        int acceptedZoom = Math.max(TerritoryMapZoom.minimumLevel(), Math.min(maximumZoomLevel(), zoomLevel));
        int acceptedRadius = Math.max(
                OrganizationDashboardPayload.MIN_TERRITORY_MAP_RADIUS,
                Math.min(effectiveMaximumRadius(), radius)
        );
        viewState = new TerritoryMapViewState(
                dimensionId,
                centerX,
                centerZ,
                acceptedRadius,
                acceptedZoom,
                followingPlayer,
                viewState.modeId(),
                viewState.showWaypoints(),
                viewState.showPois(),
                viewState.requestId()
        );
        if (dimensionId.equals(payload.territoryMapDimensionId())) {
            mapCanvas.setCenter(centerX, centerZ);
            mapCanvas.setZoomLevel(acceptedZoom);
        }
        TerritoryMapDimensionViewCache.remember(viewState);
        mapViewRequested.accept(viewState);
    }

    private int effectiveMaximumRadius() {
        return Math.max(
                OrganizationDashboardPayload.MIN_TERRITORY_MAP_RADIUS,
                Math.min(
                        payload.territoryMapMaximumRadius(),
                        ClientConfig.TERRITORY_MAP_QUALITY.get().maximumRadius()
                )
        );
    }

    private int maximumZoomLevel() {
        return TerritoryMapZoom.maximumLevel(
                Math.max(1, canvasWidth),
                Math.max(1, canvasHeight),
                Math.max(
                        OrganizationDashboardPayload.MIN_TERRITORY_MAP_RADIUS,
                        Math.min(
                                payload.territoryMapMaximumRadius(),
                                ClientConfig.TERRITORY_MAP_QUALITY.get().maximumRadius()
                        )
                )
        );
    }

    private int hoveredBlockX() {
        return mapCanvas.viewport().blockXAtPixel(cursorLocalX - canvasLeft);
    }

    private int hoveredBlockZ() {
        return mapCanvas.viewport().blockZAtPixel(cursorLocalY - canvasTop);
    }

    private OrganizationDashboardPayload.TerritoryMapChunkView hoveredCell() {
        if (!cursorInsideMap()) {
            return null;
        }
        TerritoryMapViewport viewport = mapCanvas.viewport();
        int chunkX = viewport.chunkXAtPixel(cursorLocalX - canvasLeft);
        int chunkZ = viewport.chunkZAtPixel(cursorLocalY - canvasTop);
        return mapCanvas.context().chunkAt(chunkX, chunkZ);
    }

    private OrganizationDashboardPayload.TerritoryMapChunkView selectedCell() {
        if (selectedCellKey == Long.MIN_VALUE) {
            return null;
        }
        int chunkX = (int) (selectedCellKey >> 32);
        int chunkZ = (int) selectedCellKey;
        return mapCanvas.context().chunkAt(chunkX, chunkZ);
    }

    private void selectCellAnchor(OrganizationDashboardPayload.TerritoryMapChunkView cell) {
        if (!cell.anchorChunk()
                || cell.anchorId().isBlank()
                || payload.territoryAnchors().stream().noneMatch(anchor -> anchor.anchorId().equals(cell.anchorId()))) {
            return;
        }
        selectAnchor(cell.anchorId());
    }

    private void updateCursor(EasyMouseEvent mouseEvent) {
        var localPoint = globalToLocalPoint(
                (float) mouseEvent.getMouseX(),
                (float) mouseEvent.getMouseY()
        );
        cursorLocalX = (int) Math.floor(localPoint.x);
        cursorLocalY = (int) Math.floor(localPoint.y);
    }

    private boolean cursorInsideMap() {
        return cursorLocalX >= canvasLeft
                && cursorLocalY >= canvasTop
                && cursorLocalX < canvasLeft + canvasWidth
                && cursorLocalY < canvasTop + canvasHeight;
    }

    private boolean cursorOverInterface() {
        if (inside(cursorLocalX, cursorLocalY, 8, 8, 166, 22)) {
            return true;
        }
        if (inside(cursorLocalX, cursorLocalY, 8, controlTop, CONTROL_WIDTH, CONTROL_HEIGHT)) {
            return true;
        }
        if (inside(cursorLocalX, cursorLocalY, tabLeft, 8, TAB_WIDTH, 61)) {
            return true;
        }
        if (activeSidebar != TerritoryMapSidebarTab.NONE
                && inside(cursorLocalX, cursorLocalY, drawerLeft, 4, DRAWER_WIDTH, getHeight() - 8)) {
            return true;
        }
        return tooltipVisible
                && inside(cursorLocalX, cursorLocalY, 8, 34, TOOLTIP_WIDTH, TOOLTIP_HEIGHT);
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
        OrganizationDashboardPayload.TerritoryMapChunkView selected = selectedCell();
        if (selected != null) {
            int x = (selected.chunkX() << 4) + 8;
            int z = (selected.chunkZ() << 4) + 8;
            if (selected.anchorChunk() && !selected.anchorName().isBlank()) {
                return limitChatMessage("Atlas: " + selected.anchorName() + " at "
                        + shortDimension(payload.territoryMapDimensionId()) + " " + x + ", " + z);
            }
            return limitChatMessage("Atlas: " + shortDimension(payload.territoryMapDimensionId())
                    + " chunk " + selected.chunkX() + ", " + selected.chunkZ()
                    + " near " + x + ", " + z);
        }

        OrganizationDashboardPayload.TerritoryAnchorView anchor = selectedOwnedAnchor();
        if (anchor != null) {
            return limitChatMessage("Atlas: " + anchor.displayName() + " at "
                    + shortDimension(anchor.dimensionId()) + " " + anchor.x() + ", " + anchor.z());
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return "";
        }
        BlockPos position = minecraft.player.blockPosition();
        return limitChatMessage("Atlas: my location " + shortDimension(payload.territoryMapDimensionId())
                + " " + position.getX() + ", " + position.getY() + ", " + position.getZ());
    }

    private OrganizationDashboardPayload.TerritoryAnchorView selectedOwnedAnchor() {
        return payload.territoryAnchors().stream()
                .filter(anchor -> anchor.anchorId().equals(selectedAnchorId))
                .findFirst()
                .orElse(null);
    }

    private OrganizationDashboardPayload.TerritoryMapWaypointView waypointAt(
            OrganizationDashboardPayload.TerritoryMapChunkView chunk
    ) {
        if (chunk == null) {
            return null;
        }
        return payload.territoryMapWaypoints().stream()
                .filter(waypoint -> waypoint.chunkX() == chunk.chunkX() && waypoint.chunkZ() == chunk.chunkZ())
                .findFirst()
                .orElse(null);
    }

    private OrganizationDashboardPayload.TerritoryMapPoiView poiAt(
            OrganizationDashboardPayload.TerritoryMapChunkView chunk
    ) {
        if (chunk == null) {
            return null;
        }
        return payload.territoryMapPois().stream()
                .filter(poi -> poi.chunkX() == chunk.chunkX() && poi.chunkZ() == chunk.chunkZ())
                .findFirst()
                .orElse(null);
    }

    private static boolean inside(int x, int y, int left, int top, int width, int height) {
        return x >= left && y >= top && x < left + width && y < top + height;
    }

    private static int clampDragOffset(int offset, int limit) {
        return Math.max(-limit, Math.min(limit, offset));
    }

    private static String relationTranslationKey(String relationshipId) {
        return switch (relationshipId) {
            case "MEMBER" -> "gui.guildengine.territory.relation.home_short";
            case "ALLIED" -> "gui.guildengine.territory.relation.allied_short";
            case "FOREIGN" -> "gui.guildengine.territory.relation.foreign_short";
            default -> "gui.guildengine.territory.relation.open";
        };
    }

    private static String shortDimension(String dimensionId) {
        int separator = dimensionId.indexOf(':');
        return separator >= 0 ? dimensionId.substring(separator + 1) : dimensionId;
    }

    private static String shortBlockId(String blockId) {
        if (blockId == null || blockId.isBlank()) {
            return "?";
        }
        int separator = blockId.indexOf(':');
        return separator >= 0 ? blockId.substring(separator + 1) : blockId;
    }

    private static String limitChatMessage(String message) {
        return message.length() <= 120 ? message : message.substring(0, 120);
    }

    private static long chunkKey(int chunkX, int chunkZ) {
        return ((long) chunkX << 32) ^ (chunkZ & 0xFFFFFFFFL);
    }
}
