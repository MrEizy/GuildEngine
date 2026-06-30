package net.zic.guildengine.client.ui.container;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.lucent.easygui.gui.events.EasyEvents;
import net.lucent.easygui.gui.events.type.EasyEvent;
import net.lucent.easygui.gui.events.type.EasyMouseEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.TerritoryAtlasTerrainCache;
import net.zic.guildengine.client.ui.TerritoryMapViewState;
import net.zic.guildengine.client.ui.element.EmblemDisplay;
import net.zic.guildengine.client.ui.element.HoverAwareButton;
import net.zic.guildengine.client.ui.element.UiButton;
import net.zic.guildengine.client.ui.element.UiSurface;
import net.zic.guildengine.client.ui.element.UiText;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;


public final class TerritoryInfluenceMap extends UiSurface {

    private static final int GRID_AREA_SIZE = 208;
    private static final int GRID_LEFT = 9;
    private static final int GRID_TOP = 14;
    private static final int INFO_LEFT = 226;
    private static final int ATLAS_EMPTY_COLOR = 0xFF151B24;
    private static final int ATLAS_FOG_COLOR = 0xFF26313B;

    private final OrganizationDashboardPayload payload;
    private final Consumer<String> selectedAnchorChanged;
    private final Consumer<TerritoryMapViewState> mapViewRequested;
    private final Consumer<OrganizationDashboardPayload.TerritoryMapChunkView> hoveredCellChanged;
    private final List<MapHotspot> hotspots = new ArrayList<>();
    private final int chunkPixelSize;
    private final TerritoryAtlasCanvas atlasCanvas;

    private final UiText hoverTitle;
    private final UiText hoverRelationship;
    private final UiText hoverStandard;
    private final UiText hoverCoordinates;

    private String selectedAnchorId;
    private boolean draggingMap;
    private boolean draggedBeyondClickThreshold;
    private double accumulatedDragX;
    private double accumulatedDragY;
    private long lastHoveredCellKey = Long.MIN_VALUE;

    public TerritoryInfluenceMap(
            UIFrame frame,
            int x,
            int y,
            int width,
            int height,
            OrganizationDashboardPayload payload,
            String selectedAnchorId,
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

        int radius = payload.territoryMapRadius();
        int gridChunks = radius * 2 + 1;
        this.chunkPixelSize = Math.max(8, GRID_AREA_SIZE / gridChunks);
        int usedGridSize = chunkPixelSize * gridChunks;
        int gridOffsetX = GRID_LEFT + (GRID_AREA_SIZE - usedGridSize) / 2;
        int gridOffsetY = GRID_TOP + (GRID_AREA_SIZE - usedGridSize) / 2;

        addChild(new UiText(frame, 10, 7, 116, 10,
                Component.translatable("gui.guildengine.territory.map.title"), GuildEngineTheme.TEXT_MUTED, 0.78f));
        addChild(new UiText(frame, 119, 7, 74, 10,
                shortDimension(payload.territoryMapDimensionId()), GuildEngineTheme.GOLD_MUTED, 0.68f));

        atlasCanvas = new TerritoryAtlasCanvas(
                frame,
                gridOffsetX,
                gridOffsetY,
                usedGridSize,
                payload,
                this.selectedAnchorId,
                chunkPixelSize
        );
        addChild(atlasCanvas);

        for (OrganizationDashboardPayload.TerritoryMapChunkView cell : payload.territoryMapChunks()) {
            int relativeX = cell.chunkX() - payload.territoryMapCenterChunkX();
            int relativeZ = cell.chunkZ() - payload.territoryMapCenterChunkZ();
            int cellX = gridOffsetX + (relativeX + radius) * chunkPixelSize;
            int cellY = gridOffsetY + (relativeZ + radius) * chunkPixelSize;

            MapHotspot hotspot = new MapHotspot(
                    frame,
                    cellX,
                    cellY,
                    chunkPixelSize,
                    cell,
                    () -> selectCellAnchor(cell)
            );

            hotspots.add(hotspot);
            addChild(hotspot);
        }

        hoverTitle = new UiText(frame, INFO_LEFT, 27, 168, 12,
                Component.translatable("gui.guildengine.territory.map.chunk_map"), GuildEngineTheme.TEXT_PRIMARY, 0.91f);
        hoverRelationship = new UiText(frame, INFO_LEFT, 45, 168, 11,
                Component.translatable("gui.guildengine.territory.map.mouse_hint"), GuildEngineTheme.TEXT_MUTED, 0.76f);
        hoverStandard = new UiText(frame, INFO_LEFT, 61, 168, 11,
                Component.empty(), GuildEngineTheme.TEXT_MUTED, 0.75f);
        hoverCoordinates = new UiText(frame, INFO_LEFT, 77, 168, 11,
                Component.translatable("gui.guildengine.territory.map.view", Component.translatable(zoomTranslationKey(radius))),
                GuildEngineTheme.GOLD_MUTED, 0.75f);

        addChild(hoverTitle);
        addChild(hoverRelationship);
        addChild(hoverStandard);
        addChild(hoverCoordinates);

        addChild(new UiText(frame, INFO_LEFT, 98, 168, 10,
                Component.translatable("gui.guildengine.territory.map.zoom"), GuildEngineTheme.TEXT_MUTED, 0.72f));
        UiButton zoomIn = new UiButton(frame, INFO_LEFT, 112, 29, 18,
                Component.translatable("gui.guildengine.control.increase"), this::zoomIn);
        UiButton zoomOut = new UiButton(frame, INFO_LEFT + 139, 112, 29, 18,
                Component.translatable("gui.guildengine.control.decrease"), this::zoomOut);
        zoomIn.setDisabled(radius <= OrganizationDashboardPayload.MIN_TERRITORY_MAP_RADIUS);
        zoomOut.setDisabled(radius >= OrganizationDashboardPayload.MAX_TERRITORY_MAP_RADIUS);
        addChild(zoomIn);
        addChild(new UiText(frame, INFO_LEFT + 38, 117, 94, 10,
                Component.translatable(zoomTranslationKey(radius)), GuildEngineTheme.GOLD, 0.75f).centered());
        addChild(zoomOut);

        addChild(new UiText(frame, INFO_LEFT, 139, 168, 10,
                Component.translatable("gui.guildengine.territory.map.navigate"), GuildEngineTheme.TEXT_MUTED, 0.72f));
        addChild(new UiButton(frame, INFO_LEFT, 153, 25, 18,
                Component.translatable("gui.guildengine.control.left"), () -> pan(-1, 0)));
        addChild(new UiButton(frame, INFO_LEFT + 29, 153, 25, 18,
                Component.translatable("gui.guildengine.control.up"), () -> pan(0, -1)));
        addChild(new UiButton(frame, INFO_LEFT + 58, 153, 50, 18,
                Component.translatable("gui.guildengine.territory.map.me"), this::centreOnPlayer));
        addChild(new UiButton(frame, INFO_LEFT + 112, 153, 25, 18,
                Component.translatable("gui.guildengine.control.down"), () -> pan(0, 1)));
        addChild(new UiButton(frame, INFO_LEFT + 141, 153, 25, 18,
                Component.translatable("gui.guildengine.control.right"), () -> pan(1, 0)));

        UiButton focusStandard = new UiButton(frame, INFO_LEFT, 177, 166, 17,
                Component.translatable("gui.guildengine.territory.map.flag"), this::centreOnSelectedFlag);
        focusStandard.setDisabled(selectedOwnedAnchor() == null);
        addChild(focusStandard);

        addEventListener(EasyEvents.GLOBAL_MOUSE_DOWN_EVENT, this::onMouseDown);
        addEventListener(EasyEvents.GLOBAL_MOUSE_DRAG_EVENT, this::onMouseDragged);
        addEventListener(EasyEvents.GLOBAL_MOUSE_UP_EVENT, this::onMouseUp);
        addEventListener(EasyEvents.GLOBAL_MOUSE_SCROLL_EVENT, this::onMouseScrolled);
    }

    public void setSelectedAnchorId(String selectedAnchorId) {
        this.selectedAnchorId = selectedAnchorId == null ? "" : selectedAnchorId;
        atlasCanvas.setSelectedAnchorId(this.selectedAnchorId);
    }

    @Override
    public void renderTick(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        OrganizationDashboardPayload.TerritoryMapChunkView hovered = hoveredCell();
        updateHoveredCellCallback(hovered);

        if (hovered != null) {
            updateHoverTexts(hovered);
            return;
        }

        hoverTitle.setText(Component.translatable("gui.guildengine.territory.map.centre"));
        hoverRelationship.setText(Component.translatable(
                "gui.guildengine.territory.map.chunk",
                payload.territoryMapCenterChunkX(), payload.territoryMapCenterChunkZ()
        ));
        hoverRelationship.setTextColor(GuildEngineTheme.TEXT_MUTED);
        hoverStandard.setText(Component.translatable("gui.guildengine.territory.map.mouse_hint"));
        hoverStandard.setTextColor(GuildEngineTheme.TEXT_MUTED);
        hoverCoordinates.setText(Component.translatable(
                "gui.guildengine.territory.map.view",
                Component.translatable(zoomTranslationKey(payload.territoryMapRadius()))
        ));
        hoverCoordinates.setTextColor(GuildEngineTheme.GOLD_MUTED);
    }

    private void updateHoverTexts(OrganizationDashboardPayload.TerritoryMapChunkView view) {
        TerritoryAtlasTerrainCache.Terrain terrain = TerritoryAtlasTerrainCache.resolve(
                payload.territoryMapDimensionId(),
                view
        );
        hoverTitle.setText(Component.translatable("gui.guildengine.territory.map.chunk", view.chunkX(), view.chunkZ()));

        if ("NONE".equals(view.relationshipId())) {
            hoverRelationship.setText(Component.translatable("gui.guildengine.territory.map.uninfluenced"));
            hoverRelationship.setTextColor(GuildEngineTheme.TEXT_MUTED);
        } else {
            hoverRelationship.setText(Component.translatable(
                    "gui.guildengine.territory.map.relationship",
                    Component.translatable(relationTranslationKey(view.relationshipId())),
                    view.organizationName()
            ));
            hoverRelationship.setTextColor(relationColor(view.relationshipId()));
        }

        if (view.anchorChunk()) {
            hoverStandard.setText(Component.translatable("gui.guildengine.territory.map.anchor", view.anchorName(), view.tier()));
            hoverStandard.setTextColor(GuildEngineTheme.GOLD);
        } else if (view.influenceCount() > 1) {
            hoverStandard.setText(Component.translatable("gui.guildengine.territory.map.overlap", view.influenceCount()));
            hoverStandard.setTextColor(GuildEngineTheme.GOLD_MUTED);
        } else if (view.playerChunk()) {
            hoverStandard.setText(Component.translatable("gui.guildengine.territory.map.player_here"));
            hoverStandard.setTextColor(GuildEngineTheme.JADE);
        } else if (terrain.loaded() || !terrain.blockId().isBlank()) {
            hoverStandard.setText(Component.translatable(
                    "gui.guildengine.territory.map.surface",
                    shortBlockId(terrain.blockId()),
                    terrain.height()
            ));
            hoverStandard.setTextColor(terrain.loaded() ? GuildEngineTheme.TEXT_MUTED : GuildEngineTheme.GOLD_MUTED);
        } else {
            hoverStandard.setText(Component.translatable("gui.guildengine.territory.map.unloaded_surface"));
            hoverStandard.setTextColor(GuildEngineTheme.TEXT_MUTED);
        }

        hoverCoordinates.setText(view.playerChunk()
                ? Component.translatable("gui.guildengine.territory.map.current_chunk")
                : Component.translatable("gui.guildengine.territory.map.view",
                Component.translatable(zoomTranslationKey(payload.territoryMapRadius()))));
        hoverCoordinates.setTextColor(view.playerChunk() ? GuildEngineTheme.JADE : GuildEngineTheme.GOLD_MUTED);
    }

    private void onMouseDown(EasyEvent event) {
        if (event instanceof EasyMouseEvent mouseEvent && targetsMap(mouseEvent.getTarget())) {
            draggingMap = true;
            draggedBeyondClickThreshold = false;
            accumulatedDragX = 0.0D;
            accumulatedDragY = 0.0D;
            atlasCanvas.setDragOffset(0, 0);
        }
    }

    private void onMouseDragged(EasyEvent event) {
        if (!draggingMap || !(event instanceof EasyMouseEvent mouseEvent)) {
            return;
        }

        accumulatedDragX += mouseEvent.getDragX();
        accumulatedDragY += mouseEvent.getDragY();

        if (Math.abs(accumulatedDragX) > 3.0D || Math.abs(accumulatedDragY) > 3.0D) {
            draggedBeyondClickThreshold = true;
        }

        int cell = Math.max(1, chunkPixelSize);
        int visualX = (int) Math.round(accumulatedDragX) % cell;
        int visualY = (int) Math.round(accumulatedDragY) % cell;
        atlasCanvas.setDragOffset(visualX, visualY);
    }

    private void onMouseUp(EasyEvent event) {
        if (!draggingMap) {
            return;
        }

        boolean shouldSelect = !draggedBeyondClickThreshold;
        draggingMap = false;
        atlasCanvas.setDragOffset(0, 0);

        int chunkX = (int) (-accumulatedDragX / chunkPixelSize);
        int chunkZ = (int) (-accumulatedDragY / chunkPixelSize);
        accumulatedDragX = 0.0D;
        accumulatedDragY = 0.0D;

        if (chunkX != 0 || chunkZ != 0) {
            request(
                    payload.territoryMapCenterChunkX() + chunkX,
                    payload.territoryMapCenterChunkZ() + chunkZ,
                    payload.territoryMapRadius(),
                    false
            );
            return;
        }

        if (shouldSelect && event instanceof EasyMouseEvent mouseEvent && targetsMap(mouseEvent.getTarget())) {
            selectHoveredStandard();
        }
    }

    private void onMouseScrolled(EasyEvent event) {
        if (!(event instanceof EasyMouseEvent mouseEvent) || !targetsMap(mouseEvent.getTarget())) {
            return;
        }

        if (mouseEvent.getScrollY() > 0.0D) {
            zoomTowardCursor(payload.territoryMapRadius() - 1);
        } else if (mouseEvent.getScrollY() < 0.0D) {
            zoomTowardCursor(payload.territoryMapRadius() + 1);
        }
    }

    private void selectHoveredStandard() {
        OrganizationDashboardPayload.TerritoryMapChunkView hovered = hoveredCell();
        if (hovered != null) {
            selectCellAnchor(hovered);
        }
    }

    private OrganizationDashboardPayload.TerritoryMapChunkView hoveredCell() {
        for (MapHotspot hotspot : hotspots) {
            if (hotspot.isHovered()) {
                return hotspot.view();
            }
        }
        return null;
    }

    private void updateHoveredCellCallback(OrganizationDashboardPayload.TerritoryMapChunkView hovered) {
        long key = hovered == null ? Long.MIN_VALUE + 1 : chunkKey(hovered.chunkX(), hovered.chunkZ());
        if (key == lastHoveredCellKey) {
            return;
        }
        lastHoveredCellKey = key;
        hoveredCellChanged.accept(hovered);
    }

    private boolean targetsMap(RenderableElement target) {
        RenderableElement current = target;
        while (current != null) {
            if (current instanceof MapHotspot || current instanceof TerritoryAtlasCanvas) {
                return true;
            }
            current = current.getParent();
        }
        return false;
    }

    private void selectCellAnchor(OrganizationDashboardPayload.TerritoryMapChunkView cell) {
        if (!cell.anchorChunk() || cell.anchorId().isBlank()) {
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
                Math.min(OrganizationDashboardPayload.MAX_TERRITORY_MAP_RADIUS, requestedRadius)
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
        mapViewRequested.accept(new TerritoryMapViewState(
                centerX,
                centerZ,
                Math.max(
                        OrganizationDashboardPayload.MIN_TERRITORY_MAP_RADIUS,
                        Math.min(OrganizationDashboardPayload.MAX_TERRITORY_MAP_RADIUS, radius)
                ),
                followingPlayer
        ));
    }

    private OrganizationDashboardPayload.TerritoryAnchorView selectedOwnedAnchor() {
        return payload.territoryAnchors().stream()
                .filter(anchor -> anchor.anchorId().equals(selectedAnchorId))
                .findFirst()
                .orElse(null);
    }

    private static int relationColor(String relationshipId) {
        return switch (relationshipId) {
            case "MEMBER" -> GuildEngineTheme.JADE;
            case "ALLIED" -> GuildEngineTheme.GOLD_MUTED;
            case "FOREIGN" -> GuildEngineTheme.DANGER;
            default -> GuildEngineTheme.TEXT_MUTED;
        };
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
        return switch (radius) {
            case OrganizationDashboardPayload.MIN_TERRITORY_MAP_RADIUS -> "gui.guildengine.territory.zoom.nearby";
            case OrganizationDashboardPayload.MAX_TERRITORY_MAP_RADIUS -> "gui.guildengine.territory.zoom.region";
            default -> "gui.guildengine.territory.zoom.local";
        };
    }

    private static String shortDimension(String dimensionId) {
        int colon = dimensionId.indexOf(':');
        return colon >= 0 ? dimensionId.substring(colon + 1) : dimensionId;
    }

    private static long chunkKey(int chunkX, int chunkZ) {
        return ((long) chunkX << 32) ^ (chunkZ & 0xFFFFFFFFL);
    }

    private static String shortBlockId(String blockId) {
        if (blockId == null || blockId.isBlank()) {
            return "unknown";
        }

        int colon = blockId.indexOf(':');
        return colon >= 0 ? blockId.substring(colon + 1).replace('_', ' ') : blockId.replace('_', ' ');
    }

    private static final class TerritoryAtlasCanvas extends RenderableElement {
        private final OrganizationDashboardPayload payload;
        private final List<OrganizationDashboardPayload.TerritoryMapChunkView> chunkViews;
        private final Map<Long, OrganizationDashboardPayload.TerritoryMapChunkView> chunks = new HashMap<>();
        private final Map<String, Integer> territoryColorCache = new HashMap<>();
        private final int chunkPixelSize;
        private String selectedAnchorId;
        private int dragOffsetX;
        private int dragOffsetY;

        private TerritoryAtlasCanvas(
                UIFrame frame,
                int x,
                int y,
                int size,
                OrganizationDashboardPayload payload,
                String selectedAnchorId,
                int chunkPixelSize
        ) {
            super(frame, x, y);
            this.payload = payload;
            this.chunkViews = List.copyOf(payload.territoryMapChunks());
            this.selectedAnchorId = selectedAnchorId == null ? "" : selectedAnchorId;
            this.chunkPixelSize = chunkPixelSize;
            setWidth(size);
            setHeight(size);

            for (OrganizationDashboardPayload.TerritoryMapChunkView view : chunkViews) {
                chunks.put(chunkKey(view.chunkX(), view.chunkZ()), view);
            }
        }

        private void setSelectedAnchorId(String selectedAnchorId) {
            this.selectedAnchorId = selectedAnchorId == null ? "" : selectedAnchorId;
        }

        private void setDragOffset(int dragOffsetX, int dragOffsetY) {
            this.dragOffsetX = dragOffsetX;
            this.dragOffsetY = dragOffsetY;
        }

        @Override
        public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            graphics.fill(0, 0, getWidth(), getHeight(), ATLAS_EMPTY_COLOR);

            for (OrganizationDashboardPayload.TerritoryMapChunkView view : chunkViews) {
                drawTerrainChunk(graphics, view);
            }

            for (OrganizationDashboardPayload.TerritoryMapChunkView view : chunkViews) {
                drawInfluenceBorders(graphics, view);
            }

            for (OrganizationDashboardPayload.TerritoryMapChunkView view : chunkViews) {
                drawSelectedBorders(graphics, view);
            }

            for (OrganizationDashboardPayload.TerritoryMapChunkView view : chunkViews) {
                drawMarkers(graphics, view);
            }

            graphics.fill(0, 0, getWidth(), 1, GuildEngineTheme.BORDER);
            graphics.fill(0, getHeight() - 1, getWidth(), getHeight(), GuildEngineTheme.BORDER);
            graphics.fill(0, 0, 1, getHeight(), GuildEngineTheme.BORDER);
            graphics.fill(getWidth() - 1, 0, getWidth(), getHeight(), GuildEngineTheme.BORDER);
        }

        private void drawTerrainChunk(GuiGraphicsExtractor graphics, OrganizationDashboardPayload.TerritoryMapChunkView view) {
            TerritoryAtlasTerrainCache.Terrain terrain = TerritoryAtlasTerrainCache.resolve(
                    payload.territoryMapDimensionId(),
                    view
            );
            int relativeX = view.chunkX() - payload.territoryMapCenterChunkX() + payload.territoryMapRadius();
            int relativeZ = view.chunkZ() - payload.territoryMapCenterChunkZ() + payload.territoryMapRadius();
            int x0 = relativeX * chunkPixelSize + dragOffsetX;
            int z0 = relativeZ * chunkPixelSize + dragOffsetY;
            int x1 = x0 + chunkPixelSize;
            int z1 = z0 + chunkPixelSize;

            if (!intersectsCanvas(x0, z0, x1, z1)) {
                return;
            }

            List<Integer> pixels = terrain.pixels();

            if (!terrain.loaded() && (!hasVisibleTerrainPixels(pixels) || (terrain.color() & 0x00FFFFFF) == 0)) {
                drawFoggedChunk(graphics, x0, z0, x1, z1, view);
                return;
            }

            int storedSampleCount = sampleCount(pixels.size());
            int renderSampleCount = Math.min(storedSampleCount, Math.max(1, chunkPixelSize / 2));

            if (storedSampleCount <= 1 || renderSampleCount <= 1) {
                fillClipped(graphics, x0, z0, x1, z1, displayTerrainColor(terrain.color(), terrain.loaded(), view));
                return;
            }

            for (int sampleZ = 0; sampleZ < renderSampleCount; sampleZ++) {
                for (int sampleX = 0; sampleX < renderSampleCount; sampleX++) {
                    int sourceX = sampleX * storedSampleCount / renderSampleCount;
                    int sourceZ = sampleZ * storedSampleCount / renderSampleCount;
                    int index = sourceZ * storedSampleCount + sourceX;

                    int sx0 = x0 + sampleX * chunkPixelSize / renderSampleCount;
                    int sz0 = z0 + sampleZ * chunkPixelSize / renderSampleCount;
                    int sx1 = x0 + (sampleX + 1) * chunkPixelSize / renderSampleCount;
                    int sz1 = z0 + (sampleZ + 1) * chunkPixelSize / renderSampleCount;

                    fillClipped(
                            graphics,
                            sx0,
                            sz0,
                            Math.max(sx0 + 1, sx1),
                            Math.max(sz0 + 1, sz1),
                            displayTerrainColor(pixels.get(index), terrain.loaded(), view)
                    );
                }
            }
        }

        private void drawInfluenceBorders(GuiGraphicsExtractor graphics, OrganizationDashboardPayload.TerritoryMapChunkView view) {
            if ("NONE".equals(view.relationshipId())) {
                return;
            }

            int color = territoryBorderColor(view);
            drawAreaEdges(graphics, view, 0xB0000000, 3, false);
            drawAreaEdges(graphics, view, color, 2, false);
        }

        private void drawSelectedBorders(GuiGraphicsExtractor graphics, OrganizationDashboardPayload.TerritoryMapChunkView view) {
            if (selectedAnchorId.isBlank() || !selectedAnchorId.equals(view.anchorId())) {
                return;
            }

            drawAreaEdges(graphics, view, 0xCC000000, 4, true);
            drawAreaEdges(graphics, view, GuildEngineTheme.GOLD, 2, true);
        }

        private void drawAreaEdges(
                GuiGraphicsExtractor graphics,
                OrganizationDashboardPayload.TerritoryMapChunkView view,
                int color,
                int thickness,
                boolean selectedOnly
        ) {
            int relativeX = view.chunkX() - payload.territoryMapCenterChunkX() + payload.territoryMapRadius();
            int relativeZ = view.chunkZ() - payload.territoryMapCenterChunkZ() + payload.territoryMapRadius();
            int x0 = relativeX * chunkPixelSize + dragOffsetX;
            int z0 = relativeZ * chunkPixelSize + dragOffsetY;
            int x1 = x0 + chunkPixelSize;
            int z1 = z0 + chunkPixelSize;

            if (!intersectsCanvas(x0, z0, x1, z1)) {
                return;
            }

            if (edgeVisible(view, chunkAt(view.chunkX() - 1, view.chunkZ()), selectedOnly)) {
                fillClipped(graphics, x0, z0, x0 + thickness, z1, color);
            }
            if (edgeVisible(view, chunkAt(view.chunkX() + 1, view.chunkZ()), selectedOnly)) {
                fillClipped(graphics, x1 - thickness, z0, x1, z1, color);
            }
            if (edgeVisible(view, chunkAt(view.chunkX(), view.chunkZ() - 1), selectedOnly)) {
                fillClipped(graphics, x0, z0, x1, z0 + thickness, color);
            }
            if (edgeVisible(view, chunkAt(view.chunkX(), view.chunkZ() + 1), selectedOnly)) {
                fillClipped(graphics, x0, z1 - thickness, x1, z1, color);
            }
        }

        private boolean edgeVisible(
                OrganizationDashboardPayload.TerritoryMapChunkView view,
                OrganizationDashboardPayload.TerritoryMapChunkView neighbor,
                boolean selectedOnly
        ) {
            if (selectedOnly) {
                return neighbor == null || !selectedAnchorId.equals(neighbor.anchorId());
            }

            return !sameTerritoryArea(view, neighbor);
        }

        private void drawMarkers(GuiGraphicsExtractor graphics, OrganizationDashboardPayload.TerritoryMapChunkView view) {
            int relativeX = view.chunkX() - payload.territoryMapCenterChunkX() + payload.territoryMapRadius();
            int relativeZ = view.chunkZ() - payload.territoryMapCenterChunkZ() + payload.territoryMapRadius();
            int x0 = relativeX * chunkPixelSize + dragOffsetX;
            int z0 = relativeZ * chunkPixelSize + dragOffsetY;

            if (!intersectsCanvas(x0, z0, x0 + chunkPixelSize, z0 + chunkPixelSize)) {
                return;
            }

            if (view.anchorChunk()) {
                int markerSize = Math.max(6, Math.min(chunkPixelSize - 3, 15));
                int markerX = x0 + Math.max(1, (chunkPixelSize - markerSize) / 2);
                int markerZ = z0 + Math.max(1, (chunkPixelSize - markerSize) / 2);

                if (markerX >= 0 && markerZ >= 0 && markerX + markerSize <= getWidth() && markerZ + markerSize <= getHeight()) {
                    EmblemDisplay.drawMarker(graphics, view.emblem().toEmblem(), markerX, markerZ, markerSize);
                }
            }

            if (view.influenceCount() > 1) {
                int color = GuildEngineTheme.GOLD_MUTED;
                fillClipped(graphics, x0 + 2, z0 + 2, x0 + Math.min(8, chunkPixelSize - 2), z0 + 3, color);
                fillClipped(graphics, x0 + 2, z0 + 2, x0 + 3, z0 + Math.min(8, chunkPixelSize - 2), color);
            }

            if (view.playerChunk()) {
                int centerX = x0 + chunkPixelSize / 2;
                int centerZ = z0 + chunkPixelSize / 2;
                fillClipped(graphics, centerX - 1, centerZ - 5, centerX + 2, centerZ + 6, GuildEngineTheme.JADE);
                fillClipped(graphics, centerX - 5, centerZ - 1, centerX + 6, centerZ + 2, GuildEngineTheme.JADE);
                fillClipped(graphics, centerX - 2, centerZ - 2, centerX + 3, centerZ + 3, 0xFFFFFFFF);
            }
        }

        private void drawFoggedChunk(
                GuiGraphicsExtractor graphics,
                int x0,
                int z0,
                int x1,
                int z1,
                OrganizationDashboardPayload.TerritoryMapChunkView view
        ) {
            int color = fogColor(view);

            fillClipped(graphics, x0, z0, x1, z1, color);

            for (int y = z0; y < z1; y += 5) {
                fillClipped(graphics, x0, y, x1, Math.min(y + 1, z1), 0x16000000);
            }

            for (int x = x0; x < x1; x += 5) {
                fillClipped(graphics, x, z0, Math.min(x + 1, x1), z1, 0x10000000);
            }
        }

        private boolean intersectsCanvas(int x0, int y0, int x1, int y1) {
            return x1 > 0 && y1 > 0 && x0 < getWidth() && y0 < getHeight();
        }

        private void fillClipped(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1, int color) {
            int clippedX0 = Math.max(0, x0);
            int clippedY0 = Math.max(0, y0);
            int clippedX1 = Math.min(getWidth(), x1);
            int clippedY1 = Math.min(getHeight(), y1);

            if (clippedX1 <= clippedX0 || clippedY1 <= clippedY0) {
                return;
            }

            graphics.fill(clippedX0, clippedY0, clippedX1, clippedY1, color);
        }

        private OrganizationDashboardPayload.TerritoryMapChunkView chunkAt(int chunkX, int chunkZ) {
            return chunks.get(chunkKey(chunkX, chunkZ));
        }

        private static long chunkKey(int chunkX, int chunkZ) {
            return ((long) chunkX << 32) ^ (chunkZ & 0xFFFFFFFFL);
        }

        private static int sampleCount(int pixelCount) {
            int sampleCount = (int) Math.sqrt(pixelCount);
            return sampleCount > 0 && sampleCount * sampleCount == pixelCount ? sampleCount : 1;
        }

        private static boolean hasVisibleTerrainPixels(List<Integer> pixels) {
            if (pixels == null || pixels.isEmpty()) {
                return false;
            }

            for (int color : pixels) {
                if ((color & 0x00FFFFFF) != 0) {
                    return true;
                }
            }

            return false;
        }

        private static boolean sameTerritoryArea(
                OrganizationDashboardPayload.TerritoryMapChunkView left,
                OrganizationDashboardPayload.TerritoryMapChunkView right
        ) {
            if (right == null || "NONE".equals(right.relationshipId())) {
                return false;
            }
            if (left.anchorId().isBlank() || right.anchorId().isBlank()) {
                return left.organizationName().equals(right.organizationName())
                        && left.relationshipId().equals(right.relationshipId());
            }
            return left.anchorId().equals(right.anchorId());
        }

        private int displayTerrainColor(
                int terrainColor,
                boolean terrainLoaded,
                OrganizationDashboardPayload.TerritoryMapChunkView view
        ) {
            int color = terrainLoaded ? terrainColor : darken(terrainColor, 42);
            if (!"NONE".equals(view.relationshipId())) {
                color = blend(color, territoryFillColor(view), territoryFillAmount(view));
            }
            if (view.influenceCount() > 1) {
                color = blend(color, GuildEngineTheme.GOLD, 0.08F);
            }
            return color;
        }

        private int fogColor(OrganizationDashboardPayload.TerritoryMapChunkView view) {
            if ("NONE".equals(view.relationshipId())) {
                return ATLAS_FOG_COLOR;
            }

            return blend(ATLAS_FOG_COLOR, territoryBorderColor(view), 0.28F);
        }

        private static float territoryFillAmount(OrganizationDashboardPayload.TerritoryMapChunkView view) {
            if (view.anchorChunk()) {
                return 0.36F;
            }
            return switch (view.relationshipId()) {
                case "MEMBER" -> 0.25F;
                case "ALLIED" -> 0.21F;
                case "FOREIGN" -> 0.20F;
                default -> 0.0F;
            };
        }

        private int territoryFillColor(OrganizationDashboardPayload.TerritoryMapChunkView view) {
            if (!"NONE".equals(view.relationshipId())) {
                return emblemTerritoryColor(view);
            }
            return GuildEngineTheme.PANEL;
        }

        private int territoryBorderColor(OrganizationDashboardPayload.TerritoryMapChunkView view) {
            int color = emblemTerritoryColor(view);
            return switch (view.relationshipId()) {
                case "ALLIED" -> blend(color, GuildEngineTheme.GOLD_MUTED, 0.35F);
                case "FOREIGN" -> blend(color, GuildEngineTheme.DANGER, 0.30F);
                default -> color;
            };
        }

        private int emblemTerritoryColor(OrganizationDashboardPayload.TerritoryMapChunkView view) {
            String key = view.organizationName() + '|' + view.emblem().encodedEmblem();
            return territoryColorCache.computeIfAbsent(
                    key,
                    ignored -> opaque(view.emblem().toEmblem().backgroundColor().argb())
            );
        }
    }

    private static final class MapHotspot extends HoverAwareButton {
        private final OrganizationDashboardPayload.TerritoryMapChunkView view;
        private final Runnable action;

        private MapHotspot(
                UIFrame frame,
                int x,
                int y,
                int size,
                OrganizationDashboardPayload.TerritoryMapChunkView view,
                Runnable action
        ) {
            super(frame, x, y);
            this.view = view;
            this.action = action;
            setWidth(size);
            setHeight(size);
        }

        private OrganizationDashboardPayload.TerritoryMapChunkView view() {
            return view;
        }

        @Override
        public void onClick() {
            action.run();
        }

        @Override
        public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            if (!isHovered()) {
                return;
            }

            graphics.fill(0, 0, getWidth(), 2, GuildEngineTheme.BORDER_BRIGHT);
            graphics.fill(0, getHeight() - 2, getWidth(), getHeight(), GuildEngineTheme.BORDER_BRIGHT);
            graphics.fill(0, 0, 2, getHeight(), GuildEngineTheme.BORDER_BRIGHT);
            graphics.fill(getWidth() - 2, 0, getWidth(), getHeight(), GuildEngineTheme.BORDER_BRIGHT);
        }
    }


    private static int blend(int bottom, int top, float amount) {
        float acceptedAmount = Math.max(0.0F, Math.min(1.0F, amount));
        int red = blendChannel((bottom >> 16) & 0xFF, (top >> 16) & 0xFF, acceptedAmount);
        int green = blendChannel((bottom >> 8) & 0xFF, (top >> 8) & 0xFF, acceptedAmount);
        int blue = blendChannel(bottom & 0xFF, top & 0xFF, acceptedAmount);
        return 0xFF000000 | (red << 16) | (green << 8) | blue;
    }

    private static int darken(int color, int amount) {
        int red = Math.max(0, ((color >> 16) & 0xFF) - amount);
        int green = Math.max(0, ((color >> 8) & 0xFF) - amount);
        int blue = Math.max(0, (color & 0xFF) - amount);
        return 0xFF000000 | (red << 16) | (green << 8) | blue;
    }

    private static int blendChannel(int bottom, int top, float amount) {
        return Math.round(bottom + (top - bottom) * amount);
    }

    private static int opaque(int color) {
        return 0xFF000000 | (color & 0x00FFFFFF);
    }
}