package net.zic.guildengine.client.ui.dashboard;

import net.lucent.easygui.gui.UIFrame;
import net.lucent.easygui.gui.events.EasyEvents;
import net.lucent.easygui.gui.events.type.EasyEvent;
import net.lucent.easygui.gui.events.type.EasyMouseEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.TerritoryAtlasTerrainCache;
import net.zic.guildengine.client.ui.TerritoryMapViewState;
import net.zic.guildengine.client.ui.map.TerritoryMapCanvas;
import net.zic.guildengine.client.ui.map.TerritoryMapColors;
import net.zic.guildengine.client.ui.map.TerritoryMapMode;
import net.zic.guildengine.client.ui.map.TerritoryMapViewport;
import net.zic.guildengine.client.ui.widgets.GEButton;
import net.zic.guildengine.client.ui.widgets.GEPanel;
import net.zic.guildengine.client.ui.widgets.GEText;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import net.zic.guildengine.network.payload.DashboardActionPayload;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;

public final class TerritoryInfluenceMap extends GEPanel {

    private static final int CANVAS_LEFT = 8;
    private static final int CANVAS_TOP = 20;
    private static final int CANVAS_SIZE = 208;
    private static final int INFO_LEFT = 226;
    private static final int INFO_WIDTH = 166;

    private final OrganizationDashboardPayload payload;
    private final Consumer<String> selectedAnchorChanged;
    private final Consumer<TerritoryMapViewState> mapViewRequested;
    private final Consumer<OrganizationDashboardPayload.TerritoryMapChunkView> hoveredCellChanged;
    private final Map<TerritoryMapMode, GEButton> modeButtons = new EnumMap<>(TerritoryMapMode.class);
    private final TerritoryMapCanvas mapCanvas;
    private final GEButton waypointToggle;
    private final GEButton poiToggle;
    private final GEButton addWaypoint;
    private final GEButton removeWaypoint;
    private final GEText hoverTitle;
    private final GEText hoverRelationship;
    private final GEText hoverDetail;
    private final GEText hoverCoordinates;

    private TerritoryMapViewState viewState;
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
            Consumer<OrganizationDashboardPayload.TerritoryMapChunkView> hoveredCellChanged
    ) {
        super(frame, x, y, width, height, GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER);

        this.payload = payload;
        this.selectedAnchorId = selectedAnchorId == null ? "" : selectedAnchorId;
        this.selectedAnchorChanged = selectedAnchorChanged;
        this.mapViewRequested = mapViewRequested;
        this.hoveredCellChanged = hoveredCellChanged == null ? ignored -> { } : hoveredCellChanged;
        this.viewState = new TerritoryMapViewState(
                payload.territoryMapCenterChunkX(),
                payload.territoryMapCenterChunkZ(),
                payload.territoryMapRadius(),
                viewState == null || viewState.followingPlayer(),
                viewState == null ? TerritoryMapMode.POLITICAL.id() : viewState.modeId(),
                viewState == null || viewState.showWaypoints(),
                viewState == null || viewState.showPois()
        );

        addChild(new GEText(frame, 10, 7, 119, 10,
                Component.translatable("gui.guildengine.territory.map.title"), GuildEngineTheme.TEXT_MUTED, 0.78f));
        addChild(new GEText(frame, 127, 7, 89, 10,
                shortDimension(payload.territoryMapDimensionId()), GuildEngineTheme.GOLD_MUTED, 0.67f));

        mapCanvas = new TerritoryMapCanvas(
                frame,
                CANVAS_LEFT,
                CANVAS_TOP,
                CANVAS_SIZE,
                CANVAS_SIZE,
                payload,
                this.viewState,
                this.selectedAnchorId
        );
        addChild(mapCanvas);

        addChild(new GEText(frame, INFO_LEFT, 7, INFO_WIDTH, 10,
                Component.translatable("gui.guildengine.territory.map.layers"), GuildEngineTheme.TEXT_MUTED, 0.72f));
        addModeButtons(frame);

        waypointToggle = new GEButton(frame, INFO_LEFT, 61, 81, 17,
                Component.translatable("gui.guildengine.territory.map.waypoints"), this::toggleWaypoints);
        poiToggle = new GEButton(frame, INFO_LEFT + 85, 61, 81, 17,
                Component.translatable("gui.guildengine.territory.map.pois"), this::togglePois);
        waypointToggle.setSelected(this.viewState.showWaypoints());
        poiToggle.setSelected(this.viewState.showPois());
        addChild(waypointToggle);
        addChild(poiToggle);

        hoverTitle = new GEText(frame, INFO_LEFT, 84, INFO_WIDTH, 11,
                Component.translatable("gui.guildengine.territory.map.chunk_map"), GuildEngineTheme.TEXT_PRIMARY, 0.80f);
        hoverRelationship = new GEText(frame, INFO_LEFT, 99, INFO_WIDTH, 11,
                Component.translatable("gui.guildengine.territory.map.mouse_hint"), GuildEngineTheme.TEXT_MUTED, 0.68f);
        hoverDetail = new GEText(frame, INFO_LEFT, 113, INFO_WIDTH, 11,
                Component.empty(), GuildEngineTheme.TEXT_MUTED, 0.68f);
        hoverCoordinates = new GEText(frame, INFO_LEFT, 127, INFO_WIDTH, 11,
                Component.translatable("gui.guildengine.territory.map.view",
                        Component.translatable(TerritoryMapMode.fromId(this.viewState.modeId()).translationKey())),
                GuildEngineTheme.GOLD_MUTED, 0.68f);
        addChild(hoverTitle);
        addChild(hoverRelationship);
        addChild(hoverDetail);
        addChild(hoverCoordinates);

        addZoomControls(frame);
        addNavigationControls(frame);

        addWaypoint = new GEButton(frame, INFO_LEFT, 188, 81, 17,
                Component.translatable("gui.guildengine.territory.map.add_waypoint"), this::createWaypoint);
        removeWaypoint = new GEButton(frame, INFO_LEFT + 85, 188, 81, 17,
                Component.translatable("gui.guildengine.territory.map.remove_waypoint"), this::removeWaypoint);
        addWaypoint.setDisabled(true);
        removeWaypoint.setDisabled(true);
        addChild(addWaypoint);
        addChild(removeWaypoint);

        GEButton focusStandard = new GEButton(frame, INFO_LEFT, 209, INFO_WIDTH, 17,
                Component.translatable("gui.guildengine.territory.map.flag"), this::centreOnSelectedFlag);
        focusStandard.setDisabled(selectedOwnedAnchor() == null);
        addChild(focusStandard);

        addEventListener(EasyEvents.GLOBAL_MOUSE_MOVE_EVENT, this::onMouseMoved);
        addEventListener(EasyEvents.GLOBAL_MOUSE_DOWN_EVENT, this::onMouseDown);
        addEventListener(EasyEvents.GLOBAL_MOUSE_DRAG_EVENT, this::onMouseDragged);
        addEventListener(EasyEvents.GLOBAL_MOUSE_UP_EVENT, this::onMouseUp);
        addEventListener(EasyEvents.GLOBAL_MOUSE_SCROLL_EVENT, this::onMouseScrolled);
    }

    public void setSelectedAnchorId(String selectedAnchorId) {
        this.selectedAnchorId = selectedAnchorId == null ? "" : selectedAnchorId;
        mapCanvas.setSelectedAnchorId(this.selectedAnchorId);
    }

    @Override
    public void renderTick(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        OrganizationDashboardPayload.TerritoryMapChunkView hovered = draggingMap ? null : hoveredCell();
        OrganizationDashboardPayload.TerritoryMapChunkView selected = selectedCell();
        OrganizationDashboardPayload.TerritoryMapChunkView displayed = hovered == null ? selected : hovered;

        mapCanvas.setHoveredChunk(hovered);
        mapCanvas.setSelectedChunk(selected);
        updateHoveredCellCallback(hovered);
        updateWaypointButtons(selected);

        if (displayed != null) {
            updateHoverTexts(displayed);
            return;
        }

        hoverTitle.setText(Component.translatable("gui.guildengine.territory.map.centre"));
        hoverRelationship.setText(Component.translatable(
                "gui.guildengine.territory.map.chunk",
                payload.territoryMapCenterChunkX(),
                payload.territoryMapCenterChunkZ()
        ));
        hoverRelationship.setTextColor(GuildEngineTheme.TEXT_MUTED);
        hoverDetail.setText(Component.translatable("gui.guildengine.territory.map.mouse_hint"));
        hoverDetail.setTextColor(GuildEngineTheme.TEXT_MUTED);
        hoverCoordinates.setText(Component.translatable(
                "gui.guildengine.territory.map.view",
                Component.translatable(TerritoryMapMode.fromId(viewState.modeId()).translationKey())
        ));
        hoverCoordinates.setTextColor(GuildEngineTheme.GOLD_MUTED);
    }

    private void addModeButtons(UIFrame frame) {
        addModeButton(frame, TerritoryMapMode.TERRAIN, INFO_LEFT, 20);
        addModeButton(frame, TerritoryMapMode.POLITICAL, INFO_LEFT + 85, 20);
        addModeButton(frame, TerritoryMapMode.INFLUENCE, INFO_LEFT, 40);
        addModeButton(frame, TerritoryMapMode.STANDARDS, INFO_LEFT + 85, 40);
        refreshModeButtons();
    }

    private void addModeButton(UIFrame frame, TerritoryMapMode mode, int x, int y) {
        GEButton button = new GEButton(
                frame,
                x,
                y,
                81,
                17,
                Component.translatable(mode.translationKey()),
                () -> setMode(mode)
        );
        modeButtons.put(mode, button);
        addChild(button);
    }

    private void addZoomControls(UIFrame frame) {
        int radius = payload.territoryMapRadius();
        GEButton zoomIn = new GEButton(frame, INFO_LEFT, 145, 28, 17,
                Component.translatable("gui.guildengine.control.increase"), this::zoomIn);
        GEButton zoomOut = new GEButton(frame, INFO_LEFT + 138, 145, 28, 17,
                Component.translatable("gui.guildengine.control.decrease"), this::zoomOut);
        zoomIn.setDisabled(radius <= OrganizationDashboardPayload.MIN_TERRITORY_MAP_RADIUS);
        zoomOut.setDisabled(radius >= payload.territoryMapMaximumRadius());
        addChild(zoomIn);
        addChild(new GEText(frame, INFO_LEFT + 34, 149, 98, 10,
                Component.translatable(zoomTranslationKey(radius)), GuildEngineTheme.GOLD, 0.69f).centered());
        addChild(zoomOut);
    }

    private void addNavigationControls(UIFrame frame) {
        addChild(new GEButton(frame, INFO_LEFT, 167, 28, 17,
                Component.translatable("gui.guildengine.control.left"), () -> pan(-1, 0)));
        addChild(new GEButton(frame, INFO_LEFT + 34, 167, 28, 17,
                Component.translatable("gui.guildengine.control.up"), () -> pan(0, -1)));
        addChild(new GEButton(frame, INFO_LEFT + 68, 167, 30, 17,
                Component.translatable("gui.guildengine.territory.map.me"), this::centreOnPlayer));
        addChild(new GEButton(frame, INFO_LEFT + 104, 167, 28, 17,
                Component.translatable("gui.guildengine.control.down"), () -> pan(0, 1)));
        addChild(new GEButton(frame, INFO_LEFT + 138, 167, 28, 17,
                Component.translatable("gui.guildengine.control.right"), () -> pan(1, 0)));
    }

    private void updateHoverTexts(OrganizationDashboardPayload.TerritoryMapChunkView chunk) {
        OrganizationDashboardPayload.TerritoryMapWaypointView waypoint = viewState.showWaypoints()
                ? waypointAt(chunk)
                : null;
        OrganizationDashboardPayload.TerritoryMapPoiView poi = poiAt(chunk);

        hoverTitle.setText(Component.translatable("gui.guildengine.territory.map.chunk", chunk.chunkX(), chunk.chunkZ()));

        if (waypoint != null) {
            hoverRelationship.setText(Component.literal(waypoint.displayName()));
            hoverRelationship.setTextColor(TerritoryMapColors.opaque(waypoint.color()));
            hoverDetail.setText(Component.translatable("gui.guildengine.territory.map.waypoint_coordinates",
                    waypoint.x(), waypoint.y(), waypoint.z()));
            hoverDetail.setTextColor(GuildEngineTheme.TEXT_MUTED);
        } else if (poi != null) {
            hoverRelationship.setText(Component.literal(poi.label()));
            hoverRelationship.setTextColor(TerritoryMapColors.opaque(poi.color()));
            hoverDetail.setText(poi.detail().isBlank()
                    ? Component.literal(poi.typeId())
                    : Component.literal(poi.detail()));
            hoverDetail.setTextColor(GuildEngineTheme.TEXT_MUTED);
        } else {
            updateTerritoryHover(chunk);
        }

        hoverCoordinates.setText(Component.translatable(
                "gui.guildengine.territory.map.block_coordinates",
                (chunk.chunkX() << 4) + 8,
                (chunk.chunkZ() << 4) + 8
        ));
        hoverCoordinates.setTextColor(chunk.playerChunk() ? GuildEngineTheme.JADE : GuildEngineTheme.GOLD_MUTED);
    }

    private void updateTerritoryHover(OrganizationDashboardPayload.TerritoryMapChunkView chunk) {
        if ("NONE".equals(chunk.relationshipId())) {
            hoverRelationship.setText(Component.translatable("gui.guildengine.territory.map.uninfluenced"));
            hoverRelationship.setTextColor(GuildEngineTheme.TEXT_MUTED);
        } else {
            hoverRelationship.setText(Component.translatable(
                    "gui.guildengine.territory.map.relationship",
                    Component.translatable(relationTranslationKey(chunk.relationshipId())),
                    chunk.organizationName()
            ));
            hoverRelationship.setTextColor(TerritoryMapColors.relationColor(chunk.relationshipId()));
        }

        if (chunk.anchorChunk()) {
            hoverDetail.setText(Component.translatable("gui.guildengine.territory.map.anchor", chunk.anchorName(), chunk.tier()));
            hoverDetail.setTextColor(GuildEngineTheme.GOLD);
        } else if (chunk.influenceCount() > 1) {
            hoverDetail.setText(Component.translatable("gui.guildengine.territory.map.overlap", chunk.influenceCount()));
            hoverDetail.setTextColor(GuildEngineTheme.GOLD_MUTED);
        } else if (chunk.playerChunk()) {
            hoverDetail.setText(Component.translatable("gui.guildengine.territory.map.player_here"));
            hoverDetail.setTextColor(GuildEngineTheme.JADE);
        } else {
            TerritoryAtlasTerrainCache.Terrain terrain = TerritoryAtlasTerrainCache.resolve(
                    payload.territoryMapDimensionId(),
                    chunk
            );
            if (terrain.loaded() || !terrain.blockId().isBlank()) {
                hoverDetail.setText(Component.translatable(
                        "gui.guildengine.territory.map.surface",
                        shortBlockId(terrain.blockId()),
                        terrain.height()
                ));
            } else {
                hoverDetail.setText(Component.translatable("gui.guildengine.territory.map.unloaded_surface"));
            }
            hoverDetail.setTextColor(terrain.loaded() ? GuildEngineTheme.TEXT_MUTED : GuildEngineTheme.GOLD_MUTED);
        }
    }

    private void updateWaypointButtons(OrganizationDashboardPayload.TerritoryMapChunkView hovered) {
        OrganizationDashboardPayload.TerritoryMapWaypointView waypoint = waypointAt(hovered);
        addWaypoint.setDisabled(hovered == null || waypoint != null);
        removeWaypoint.setDisabled(!viewState.showWaypoints() || waypoint == null);
    }

    private void setMode(TerritoryMapMode mode) {
        viewState = viewState.withMode(mode.id());
        mapCanvas.setMode(mode);
        refreshModeButtons();
        mapViewRequested.accept(viewState);
    }

    private void refreshModeButtons() {
        TerritoryMapMode selectedMode = TerritoryMapMode.fromId(viewState.modeId());
        for (Map.Entry<TerritoryMapMode, GEButton> entry : modeButtons.entrySet()) {
            entry.getValue().setSelected(entry.getKey() == selectedMode);
        }
    }

    private void toggleWaypoints() {
        viewState = viewState.withWaypoints(!viewState.showWaypoints());
        waypointToggle.setSelected(viewState.showWaypoints());
        mapCanvas.setShowWaypoints(viewState.showWaypoints());
        mapViewRequested.accept(viewState);
    }

    private void togglePois() {
        viewState = viewState.withPois(!viewState.showPois());
        poiToggle.setSelected(viewState.showPois());
        mapCanvas.setShowPois(viewState.showPois());
        mapViewRequested.accept(viewState);
    }

    private void createWaypoint() {
        OrganizationDashboardPayload.TerritoryMapChunkView selected = selectedCell();
        if (selected == null || waypointAt(selected) != null) {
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
                payload.territoryMapCenterChunkX(),
                payload.territoryMapCenterChunkZ(),
                payload.territoryMapRadius()
        ));
    }

    private void removeWaypoint() {
        OrganizationDashboardPayload.TerritoryMapWaypointView waypoint = waypointAt(selectedCell());
        if (waypoint == null) {
            return;
        }

        ClientPacketDistributor.sendToServer(DashboardActionPayload.deleteTerritoryWaypoint(
                waypoint.waypointId(),
                payload.territoryMapCenterChunkX(),
                payload.territoryMapCenterChunkZ(),
                payload.territoryMapRadius()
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
        if (!cursorInsideMap()) {
            return;
        }

        draggingMap = true;
        draggedBeyondClickThreshold = false;
        dragStartLocalX = cursorLocalX;
        dragStartLocalY = cursorLocalY;
        dragOffsetX = 0;
        dragOffsetY = 0;
        mapCanvas.setDragOffset(0, 0);
    }

    private void onMouseDragged(EasyEvent event) {
        if (!draggingMap || !(event instanceof EasyMouseEvent mouseEvent)) {
            return;
        }

        updateCursor(mouseEvent);
        dragOffsetX = clampDragOffset(cursorLocalX - dragStartLocalX);
        dragOffsetY = clampDragOffset(cursorLocalY - dragStartLocalY);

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
            dragOffsetX = clampDragOffset(cursorLocalX - dragStartLocalX);
            dragOffsetY = clampDragOffset(cursorLocalY - dragStartLocalY);
        }

        boolean shouldSelect = !draggedBeyondClickThreshold;
        int cell = Math.max(1, mapCanvas.viewport().chunkPixelSize());
        int changeX = (int) Math.round(-dragOffsetX / (double) cell);
        int changeZ = (int) Math.round(-dragOffsetY / (double) cell);

        draggingMap = false;

        if (changeX != 0 || changeZ != 0) {
            mapCanvas.setDragOffset(-changeX * cell, -changeZ * cell);
            dragOffsetX = 0;
            dragOffsetY = 0;
            request(
                    payload.territoryMapCenterChunkX() + changeX,
                    payload.territoryMapCenterChunkZ() + changeZ,
                    payload.territoryMapRadius(),
                    false
            );
            return;
        }

        dragOffsetX = 0;
        dragOffsetY = 0;
        mapCanvas.setDragOffset(0, 0);

        if (shouldSelect && event instanceof EasyMouseEvent) {
            OrganizationDashboardPayload.TerritoryMapChunkView hovered = hoveredCell();
            if (hovered != null) {
                selectedCellKey = chunkKey(hovered.chunkX(), hovered.chunkZ());
                selectCellAnchor(hovered);
            }
        }
    }

    private void onMouseScrolled(EasyEvent event) {
        if (!(event instanceof EasyMouseEvent mouseEvent)) {
            return;
        }

        updateCursor(mouseEvent);
        if (!cursorInsideMap()) {
            return;
        }

        if (mouseEvent.getScrollY() > 0.0D) {
            zoomTowardCursor(payload.territoryMapRadius() - 1);
        } else if (mouseEvent.getScrollY() < 0.0D) {
            zoomTowardCursor(payload.territoryMapRadius() + 1);
        }
    }

    private static int clampDragOffset(int offset) {
        return Math.max(-CANVAS_SIZE, Math.min(CANVAS_SIZE, offset));
    }

    private OrganizationDashboardPayload.TerritoryMapChunkView hoveredCell() {
        if (!cursorInsideMap()) {
            return null;
        }

        TerritoryMapViewport viewport = mapCanvas.viewport();
        int chunkX = viewport.chunkXAtPixel(cursorLocalX - CANVAS_LEFT);
        int chunkZ = viewport.chunkZAtPixel(cursorLocalY - CANVAS_TOP);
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

    private void updateHoveredCellCallback(OrganizationDashboardPayload.TerritoryMapChunkView hovered) {
        long key = hovered == null ? Long.MIN_VALUE + 1 : chunkKey(hovered.chunkX(), hovered.chunkZ());
        if (key == lastHoveredCellKey) {
            return;
        }
        lastHoveredCellKey = key;
        hoveredCellChanged.accept(hovered);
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
        return cursorLocalX >= CANVAS_LEFT
                && cursorLocalY >= CANVAS_TOP
                && cursorLocalX < CANVAS_LEFT + CANVAS_SIZE
                && cursorLocalY < CANVAS_TOP + CANVAS_SIZE;
    }

    private void selectCellAnchor(OrganizationDashboardPayload.TerritoryMapChunkView cell) {
        if (!cell.anchorChunk()
                || cell.anchorId().isBlank()
                || payload.territoryAnchors().stream().noneMatch(anchor -> anchor.anchorId().equals(cell.anchorId()))) {
            return;
        }

        selectedAnchorId = cell.anchorId();
        selectedAnchorChanged.accept(selectedAnchorId);
        setSelectedAnchorId(selectedAnchorId);
    }

    private void zoomIn() {
        request(payload.territoryMapCenterChunkX(), payload.territoryMapCenterChunkZ(), payload.territoryMapRadius() - 1, false);
    }

    private void zoomOut() {
        request(payload.territoryMapCenterChunkX(), payload.territoryMapCenterChunkZ(), payload.territoryMapRadius() + 1, false);
    }

    private void zoomTowardCursor(int requestedRadius) {
        int newRadius = Math.max(
                OrganizationDashboardPayload.MIN_TERRITORY_MAP_RADIUS,
                Math.min(payload.territoryMapMaximumRadius(), requestedRadius)
        );
        int oldRadius = payload.territoryMapRadius();
        if (newRadius == oldRadius) {
            return;
        }

        OrganizationDashboardPayload.TerritoryMapChunkView hovered = hoveredCell();
        if (hovered == null || oldRadius <= 0) {
            request(payload.territoryMapCenterChunkX(), payload.territoryMapCenterChunkZ(), newRadius, false);
            return;
        }

        double scale = newRadius / (double) oldRadius;
        int centerX = hovered.chunkX() - (int) Math.round((hovered.chunkX() - payload.territoryMapCenterChunkX()) * scale);
        int centerZ = hovered.chunkZ() - (int) Math.round((hovered.chunkZ() - payload.territoryMapCenterChunkZ()) * scale);
        request(centerX, centerZ, newRadius, false);
    }

    private void pan(int directionX, int directionZ) {
        int movement = Math.max(1, payload.territoryMapRadius() - 2);
        request(
                payload.territoryMapCenterChunkX() + directionX * movement,
                payload.territoryMapCenterChunkZ() + directionZ * movement,
                payload.territoryMapRadius(),
                false
        );
    }

    private void centreOnPlayer() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }

        request(
                minecraft.player.blockPosition().getX() >> 4,
                minecraft.player.blockPosition().getZ() >> 4,
                payload.territoryMapRadius(),
                true
        );
    }

    private void centreOnSelectedFlag() {
        OrganizationDashboardPayload.TerritoryAnchorView anchor = selectedOwnedAnchor();
        if (anchor != null) {
            request(anchor.x() >> 4, anchor.z() >> 4, payload.territoryMapRadius(), false);
        }
    }

    private void request(int centerX, int centerZ, int radius, boolean followingPlayer) {
        viewState = new TerritoryMapViewState(
                centerX,
                centerZ,
                Math.max(
                        OrganizationDashboardPayload.MIN_TERRITORY_MAP_RADIUS,
                        Math.min(payload.territoryMapMaximumRadius(), radius)
                ),
                followingPlayer,
                viewState.modeId(),
                viewState.showWaypoints(),
                viewState.showPois()
        );
        mapViewRequested.accept(viewState);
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
        if (chunk == null || !viewState.showPois()) {
            return null;
        }
        return payload.territoryMapPois().stream()
                .filter(poi -> poi.chunkX() == chunk.chunkX() && poi.chunkZ() == chunk.chunkZ())
                .findFirst()
                .orElse(null);
    }

    private static String relationTranslationKey(String relationshipId) {
        return switch (relationshipId) {
            case "MEMBER" -> "gui.guildengine.territory.relation.home_short";
            case "ALLIED" -> "gui.guildengine.territory.relation.allied_short";
            case "FOREIGN" -> "gui.guildengine.territory.relation.foreign_short";
            default -> "gui.guildengine.territory.relation.open";
        };
    }

    private static String zoomTranslationKey(int radius) {
        if (radius <= 4) {
            return "gui.guildengine.territory.map.zoom.near";
        }
        if (radius <= 7) {
            return "gui.guildengine.territory.map.zoom.medium";
        }
        return "gui.guildengine.territory.map.zoom.far";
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

    private static long chunkKey(int chunkX, int chunkZ) {
        return ((long) chunkX << 32) ^ (chunkZ & 0xFFFFFFFFL);
    }

}
