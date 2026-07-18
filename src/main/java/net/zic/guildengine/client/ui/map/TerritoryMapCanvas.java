package net.zic.guildengine.client.ui.map;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.zic.guildengine.GuildEngine;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.TerritoryMapViewState;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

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

    public void setShowWaypoints(boolean visible) {
        context.setShowWaypoints(visible);
    }

    public void setShowPois(boolean visible) {
        context.setShowPois(visible);
    }

    public void setCenter(int centerChunkX, int centerChunkZ) {
        context.viewport().setCenter(centerChunkX, centerChunkZ);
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
    public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, getWidth(), getHeight(), 0xFF111821);

        for (TerritoryMapLayer layer : TerritoryMapLayerRegistry.layers()) {
            try {
                if (layer.visible(context)) {
                    layer.render(graphics, context);
                }
            } catch (RuntimeException exception) {
                GuildEngine.LOGGER.error("Territory map layer failed: {}", layer.getClass().getName(), exception);
            }
        }

        drawCursor(graphics, context.selectedChunk(), GuildEngineTheme.GOLD_MUTED, 2);
        drawCursor(graphics, context.hoveredChunk(), GuildEngineTheme.BORDER_BRIGHT, 1);

        graphics.fill(0, 0, getWidth(), 1, GuildEngineTheme.BORDER_BRIGHT);
        graphics.fill(0, getHeight() - 1, getWidth(), getHeight(), GuildEngineTheme.BORDER_BRIGHT);
        graphics.fill(0, 0, 1, getHeight(), GuildEngineTheme.BORDER_BRIGHT);
        graphics.fill(getWidth() - 1, 0, getWidth(), getHeight(), GuildEngineTheme.BORDER_BRIGHT);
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
        int right = left + viewport.chunkPixelSize();
        int bottom = top + viewport.chunkPixelSize();

        context.fillClipped(graphics, left, top, right, top + thickness, color);
        context.fillClipped(graphics, left, bottom - thickness, right, bottom, color);
        context.fillClipped(graphics, left, top, left + thickness, bottom, color);
        context.fillClipped(graphics, right - thickness, top, right, bottom, color);
    }
}
