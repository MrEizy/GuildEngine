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
import net.zic.guildengine.client.ui.TerritoryMapViewState;
import net.zic.guildengine.client.ui.element.EmblemDisplay;
import net.zic.guildengine.client.ui.element.HoverAwareButton;
import net.zic.guildengine.client.ui.element.UiButton;
import net.zic.guildengine.client.ui.element.UiSurface;
import net.zic.guildengine.client.ui.element.UiText;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import net.zic.guildengine.emblem.EmblemLayer;
import net.zic.guildengine.emblem.EmblemSymbol;
import net.zic.guildengine.emblem.OrganizationEmblem;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;


public final class TerritoryInfluenceMap extends UiSurface {

    private static final int GRID_AREA_SIZE = 176;
    private static final int GRID_LEFT = 10;
    private static final int GRID_TOP = 23;
    private static final int INFO_LEFT = 201;

    private final OrganizationDashboardPayload payload;
    private final Consumer<String> selectedAnchorChanged;
    private final Consumer<TerritoryMapViewState> mapViewRequested;
    private final List<MapCell> cells = new ArrayList<>();
    private final int cellSize;

    private final UiText hoverTitle;
    private final UiText hoverRelationship;
    private final UiText hoverStandard;
    private final UiText hoverCoordinates;

    private String selectedAnchorId;
    private boolean draggingMap;
    private double accumulatedDragX;
    private double accumulatedDragY;

    public TerritoryInfluenceMap(
            UIFrame frame,
            int x,
            int y,
            int width,
            int height,
            OrganizationDashboardPayload payload,
            String selectedAnchorId,
            Consumer<String> selectedAnchorChanged,
            Consumer<TerritoryMapViewState> mapViewRequested
    ) {
        super(frame, x, y, width, height, GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER);

        this.payload = payload;
        this.selectedAnchorId = selectedAnchorId == null ? "" : selectedAnchorId;
        this.selectedAnchorChanged = selectedAnchorChanged;
        this.mapViewRequested = mapViewRequested;

        int radius = payload.territoryMapRadius();
        int gridCells = radius * 2 + 1;
        this.cellSize = Math.max(8, GRID_AREA_SIZE / gridCells);
        int usedGridSize = cellSize * gridCells;
        int gridOffsetX = GRID_LEFT + (GRID_AREA_SIZE - usedGridSize) / 2;
        int gridOffsetY = GRID_TOP + (GRID_AREA_SIZE - usedGridSize) / 2;

        addChild(new UiText(frame, 10, 7, 116, 10,
                Component.translatable("gui.guildengine.territory.map.title"), GuildEngineTheme.TEXT_MUTED, 0.78f));
        addChild(new UiText(frame, 119, 7, 74, 10,
                shortDimension(payload.territoryMapDimensionId()), GuildEngineTheme.GOLD_MUTED, 0.68f));

        for (OrganizationDashboardPayload.TerritoryMapChunkView cell : payload.territoryMapChunks()) {
            int relativeX = cell.chunkX() - payload.territoryMapCenterChunkX();
            int relativeZ = cell.chunkZ() - payload.territoryMapCenterChunkZ();
            int cellX = gridOffsetX + (relativeX + radius) * cellSize;
            int cellY = gridOffsetY + (relativeZ + radius) * cellSize;

            MapCell renderedCell = new MapCell(
                    frame,
                    cellX,
                    cellY,
                    cellSize,
                    cell,
                    this.selectedAnchorId,
                    () -> selectCellAnchor(cell)
            );

            cells.add(renderedCell);
            addChild(renderedCell);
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
        for (MapCell cell : cells) {
            cell.setSelectedAnchorId(this.selectedAnchorId);
        }
    }

    @Override
    public void renderTick(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        for (MapCell cell : cells) {
            if (!cell.isHovered()) {
                continue;
            }

            OrganizationDashboardPayload.TerritoryMapChunkView view = cell.view();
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
            } else if (view.terrainLoaded()) {
                hoverStandard.setText(Component.translatable(
                        "gui.guildengine.territory.map.surface",
                        shortBlockId(view.terrainBlockId()),
                        view.terrainHeight()
                ));
                hoverStandard.setTextColor(GuildEngineTheme.TEXT_MUTED);
            } else {
                hoverStandard.setText(Component.translatable("gui.guildengine.territory.map.unloaded_surface"));
                hoverStandard.setTextColor(GuildEngineTheme.TEXT_MUTED);
            }

            hoverCoordinates.setText(view.playerChunk()
                    ? Component.translatable("gui.guildengine.territory.map.current_chunk")
                    : Component.translatable("gui.guildengine.territory.map.view",
                            Component.translatable(zoomTranslationKey(payload.territoryMapRadius()))));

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

    private void onMouseDown(EasyEvent event) {
        if (event instanceof EasyMouseEvent mouseEvent && targetsMapCell(mouseEvent.getTarget())) {
            draggingMap = true;
            accumulatedDragX = 0.0D;
            accumulatedDragY = 0.0D;
        }
    }

    private void onMouseDragged(EasyEvent event) {
        if (!draggingMap || !(event instanceof EasyMouseEvent mouseEvent)) {
            return;
        }
        accumulatedDragX += mouseEvent.getDragX();
        accumulatedDragY += mouseEvent.getDragY();
    }

    private void onMouseUp(EasyEvent event) {
        if (!draggingMap) {
            return;
        }
        draggingMap = false;

        int chunkX = (int) Math.round(-accumulatedDragX / cellSize);
        int chunkZ = (int) Math.round(-accumulatedDragY / cellSize);
        if (chunkX != 0 || chunkZ != 0) {
            request(
                    payload.territoryMapCenterChunkX() + chunkX,
                    payload.territoryMapCenterChunkZ() + chunkZ,
                    payload.territoryMapRadius(),
                    false
            );
        }
    }

    private void onMouseScrolled(EasyEvent event) {
        if (!(event instanceof EasyMouseEvent mouseEvent) || !targetsMapCell(mouseEvent.getTarget())) {
            return;
        }

        if (mouseEvent.getScrollY() > 0.0D) {
            zoomIn();
        } else if (mouseEvent.getScrollY() < 0.0D) {
            zoomOut();
        }
    }

    private boolean targetsMapCell(RenderableElement target) {
        RenderableElement current = target;
        while (current != null) {
            if (current instanceof MapCell) {
                return true;
            }
            current = current.getParent();
        }
        return false;
    }

    private void selectCellAnchor(OrganizationDashboardPayload.TerritoryMapChunkView cell) {
        if (!cell.anchorChunk() || !"MEMBER".equals(cell.relationshipId()) || cell.anchorId().isBlank()) {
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

    private static String shortBlockId(String blockId) {
        if (blockId == null || blockId.isBlank()) {
            return "unknown";
        }

        int colon = blockId.indexOf(':');
        return colon >= 0 ? blockId.substring(colon + 1).replace('_', ' ') : blockId.replace('_', ' ');
    }

    private static final class MapCell extends HoverAwareButton {
        private final int cellSize;
        private final OrganizationDashboardPayload.TerritoryMapChunkView view;
        private final Runnable action;
        private String selectedAnchorId;

        private MapCell(UIFrame frame, int x, int y, int cellSize,
                        OrganizationDashboardPayload.TerritoryMapChunkView view,
                        String selectedAnchorId, Runnable action) {
            super(frame, x, y);
            this.cellSize = cellSize;
            this.view = view;
            this.selectedAnchorId = selectedAnchorId == null ? "" : selectedAnchorId;
            this.action = action;
            setWidth(cellSize - 1);
            setHeight(cellSize - 1);
        }

        private OrganizationDashboardPayload.TerritoryMapChunkView view() {
            return view;
        }

        private void setSelectedAnchorId(String selectedAnchorId) {
            this.selectedAnchorId = selectedAnchorId == null ? "" : selectedAnchorId;
        }

        @Override
        public void onClick() {
            action.run();
        }

        @Override
        public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            int background = view.terrainLoaded() ? view.terrainColor() : 0xFF16120E;
            int influenceOverlay = influenceOverlay(view);
            if (!"NONE".equals(view.relationshipId())) {
                background = blend(background, influenceOverlay, view.anchorChunk() ? 0.46F : 0.31F);
            }

            int border = isHovered() ? GuildEngineTheme.BORDER_BRIGHT : darken(background, 34);
            if (view.anchorId().equals(selectedAnchorId) && view.anchorChunk()) {
                border = GuildEngineTheme.GOLD;
            } else if (view.anchorChunk()) {
                border = emblemMainColor(view.emblem().toEmblem());
            } else if (view.playerChunk()) {
                border = GuildEngineTheme.JADE;
            }

            graphics.fill(0, 0, getWidth(), getHeight(), background);
            graphics.fill(0, 0, getWidth(), 1, border);
            graphics.fill(0, getHeight() - 1, getWidth(), getHeight(), border);
            graphics.fill(0, 0, 1, getHeight(), border);
            graphics.fill(getWidth() - 1, 0, getWidth(), getHeight(), border);

            if (view.anchorChunk()) {
                int markerSize = Math.max(4, Math.min(cellSize - 4, 13));
                int markerPosition = Math.max(2, (getWidth() - markerSize) / 2);
                EmblemDisplay.drawMarker(graphics, view.emblem().toEmblem(), markerPosition, markerPosition, markerSize);
            } else if (view.playerChunk()) {
                int center = getWidth() / 2;
                graphics.fill(center - 1, center - 3, center + 1, center + 4, GuildEngineTheme.JADE);
                graphics.fill(center - 3, center - 1, center + 4, center + 1, GuildEngineTheme.JADE);
            }
        }

        private static int influenceOverlay(OrganizationDashboardPayload.TerritoryMapChunkView view) {
            return switch (view.relationshipId()) {
                case "MEMBER" -> emblemMainColor(view.emblem().toEmblem());
                case "ALLIED" -> GuildEngineTheme.GOLD_MUTED;
                case "FOREIGN" -> GuildEngineTheme.DANGER;
                default -> GuildEngineTheme.PANEL;
            };
        }

        private static int emblemMainColor(OrganizationEmblem emblem) {
            for (EmblemLayer layer : emblem.layers()) {
                if (layer.symbol() != EmblemSymbol.NONE) {
                    return opaque(layer.color().argb());
                }
            }

            return opaque(emblem.borderColor().argb());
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

}
