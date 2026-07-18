package net.zic.guildengine.client.ui.map;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.zic.guildengine.GuildEngine;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.TerritoryMapViewState;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

import java.util.LinkedHashMap;
import java.util.Map;

public final class TerritoryMapCanvas extends RenderableElement {

    private final TerritoryMapRenderContext context;

    public TerritoryMapCanvas(
            UIFrame frame,
            int x,
            int y,
            int width,
            int height,
            OrganizationDashboardPayload payload,
            TerritoryMapViewState viewState,
            String selectedAnchorId
    ) {
        super(frame, x, y);
        setWidth(width);
        setHeight(height);

        TerritoryMapViewport viewport = new TerritoryMapViewport(
                payload.territoryMapCenterChunkX(),
                payload.territoryMapCenterChunkZ(),
                payload.territoryMapRadius(),
                viewState.zoomLevel(),
                width,
                height
        );
        this.context = new TerritoryMapRenderContext(
                payload,
                viewport,
                TerritoryMapMode.fromId(viewState.modeId()),
                selectedAnchorId,
                viewState.showWaypoints(),
                viewState.showPois()
        );
    }

    public TerritoryMapViewport viewport() {
        return context.viewport();
    }

    public TerritoryMapRenderContext context() {
        return context;
    }

    public void setSelectedAnchorId(String selectedAnchorId) {
        context.setSelectedAnchorId(selectedAnchorId);
    }

    public void setMode(TerritoryMapMode mode) {
        context.setMode(mode);
    }

    public void applyPreset(TerritoryMapMode mode) {
        context.applyPreset(mode);
    }

    public void setLayerEnabled(TerritoryMapLayerType layer, boolean enabled) {
        context.setLayerEnabled(layer, enabled);
    }

    public void setShowWaypoints(boolean visible) {
        context.setShowWaypoints(visible);
    }

    public void setShowPois(boolean visible) {
        context.setShowPois(visible);
    }

    public void setCenter(int centerChunkX, int centerChunkZ) {
        context.viewport().setCenter(centerChunkX, centerChunkZ);
    }

    public void setZoomLevel(int zoomLevel) {
        context.viewport().setZoomLevel(zoomLevel);
    }

    public void setDragOffset(int dragOffsetX, int dragOffsetY) {
        context.viewport().setDragOffset(dragOffsetX, dragOffsetY);
    }

    public void setHoveredChunk(OrganizationDashboardPayload.TerritoryMapChunkView chunk) {
        context.setHoveredChunk(chunk);
    }

    public void setSelectedChunk(OrganizationDashboardPayload.TerritoryMapChunkView chunk) {
        context.setSelectedChunk(chunk);
    }

    @Override
    public RenderableElement getHighestPriorityChildWithBoundedPoint(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY
    ) {
        return null;
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        long frameStart = System.nanoTime();
        Map<String, Long> layerTimes = new LinkedHashMap<>();
        graphics.fill(0, 0, getWidth(), getHeight(), 0xFF111821);

        for (TerritoryMapLayer layer : TerritoryMapLayerRegistry.layers()) {
            long layerStart = System.nanoTime();
            try {
                if (layer.visible(context)) {
                    layer.render(graphics, context);
                }
            } catch (RuntimeException exception) {
                GuildEngine.LOGGER.error("Territory map layer failed: {}", layer.getClass().getName(), exception);
            } finally {
                layerTimes.put(layer.getClass().getSimpleName(), System.nanoTime() - layerStart);
            }
        }

        drawCursor(graphics, context.selectedChunk(), GuildEngineTheme.GOLD_MUTED, 2);
        drawCursor(graphics, context.hoveredChunk(), GuildEngineTheme.BORDER_BRIGHT, 1);

        graphics.fill(0, 0, getWidth(), 1, GuildEngineTheme.BORDER_BRIGHT);
        graphics.fill(0, getHeight() - 1, getWidth(), getHeight(), GuildEngineTheme.BORDER_BRIGHT);
        graphics.fill(0, 0, 1, getHeight(), GuildEngineTheme.BORDER_BRIGHT);
        graphics.fill(getWidth() - 1, 0, getWidth(), getHeight(), GuildEngineTheme.BORDER_BRIGHT);
        TerritoryMapPerformanceTracker.recordFrame(System.nanoTime() - frameStart, layerTimes);
    }

    private void drawCursor(
            GuiGraphicsExtractor graphics,
            OrganizationDashboardPayload.TerritoryMapChunkView chunk,
            int color,
            int thickness
    ) {
        if (chunk == null) {
            return;
        }

        TerritoryMapViewport viewport = context.viewport();
        int left = viewport.chunkLeft(chunk.chunkX());
        int top = viewport.chunkTop(chunk.chunkZ());
        int right = viewport.chunkRight(chunk.chunkX());
        int bottom = viewport.chunkBottom(chunk.chunkZ());
        int acceptedThickness = Math.max(1, Math.min(thickness, Math.max(1, Math.min(right - left, bottom - top) / 3)));

        context.fillClipped(graphics, left, top, right, top + acceptedThickness, color);
        context.fillClipped(graphics, left, bottom - acceptedThickness, right, bottom, color);
        context.fillClipped(graphics, left, top, left + acceptedThickness, bottom, color);
        context.fillClipped(graphics, right - acceptedThickness, top, right, bottom, color);
    }
}
