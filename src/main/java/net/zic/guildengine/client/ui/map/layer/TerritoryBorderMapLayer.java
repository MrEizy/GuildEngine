package net.zic.guildengine.client.ui.map.layer;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.map.TerritoryMapLayer;
import net.zic.guildengine.client.ui.map.TerritoryMapLayerType;
import net.zic.guildengine.client.ui.map.TerritoryMapRenderContext;
import net.zic.guildengine.client.ui.map.TerritoryMapViewport;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

public final class TerritoryBorderMapLayer implements TerritoryMapLayer {

    @Override
    public int priority() {
        return 220;
    }

    @Override
    public boolean visible(TerritoryMapRenderContext context) {
        return context.layerEnabled(TerritoryMapLayerType.BORDERS);
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, TerritoryMapRenderContext context) {
        int baseThickness = borderThickness(context.viewport());
        for (OrganizationDashboardPayload.TerritoryMapChunkView chunk : context.chunks()) {
            if ("NONE".equals(chunk.relationshipId())) {
                continue;
            }

            int color = context.territoryColor(chunk);
            drawAreaEdges(graphics, context, chunk, 0xB0000000, baseThickness + 1, false);
            drawAreaEdges(graphics, context, chunk, color, baseThickness, false);

            if (!context.selectedAnchorId().isBlank()
                    && context.selectedAnchorId().equals(chunk.anchorId())) {
                drawAreaEdges(graphics, context, chunk, 0xD8000000, baseThickness + 2, true);
                drawAreaEdges(graphics, context, chunk, GuildEngineTheme.GOLD, baseThickness, true);
            }
        }
    }

    private void drawAreaEdges(
            GuiGraphicsExtractor graphics,
            TerritoryMapRenderContext context,
            OrganizationDashboardPayload.TerritoryMapChunkView chunk,
            int color,
            int thickness,
            boolean selectedOnly
    ) {
        TerritoryMapViewport viewport = context.viewport();
        int left = viewport.chunkLeft(chunk.chunkX());
        int top = viewport.chunkTop(chunk.chunkZ());
        int right = viewport.chunkRight(chunk.chunkX());
        int bottom = viewport.chunkBottom(chunk.chunkZ());

        if (!viewport.intersects(left, top, right, bottom)) {
            return;
        }

        int acceptedThickness = Math.max(1, Math.min(thickness, Math.max(1, Math.min(right - left, bottom - top) / 2)));
        if (edgeVisible(context, chunk, context.chunkAt(chunk.chunkX() - 1, chunk.chunkZ()), selectedOnly)) {
            context.fillClipped(graphics, left, top, left + acceptedThickness, bottom, color);
        }
        if (edgeVisible(context, chunk, context.chunkAt(chunk.chunkX() + 1, chunk.chunkZ()), selectedOnly)) {
            context.fillClipped(graphics, right - acceptedThickness, top, right, bottom, color);
        }
        if (edgeVisible(context, chunk, context.chunkAt(chunk.chunkX(), chunk.chunkZ() - 1), selectedOnly)) {
            context.fillClipped(graphics, left, top, right, top + acceptedThickness, color);
        }
        if (edgeVisible(context, chunk, context.chunkAt(chunk.chunkX(), chunk.chunkZ() + 1), selectedOnly)) {
            context.fillClipped(graphics, left, bottom - acceptedThickness, right, bottom, color);
        }
    }

    private boolean edgeVisible(
            TerritoryMapRenderContext context,
            OrganizationDashboardPayload.TerritoryMapChunkView chunk,
            OrganizationDashboardPayload.TerritoryMapChunkView neighbor,
            boolean selectedOnly
    ) {
        if (selectedOnly) {
            return neighbor == null || !context.selectedAnchorId().equals(neighbor.anchorId());
        }
        return !TerritoryMapRenderContext.sameTerritoryArea(chunk, neighbor);
    }

    private static int borderThickness(TerritoryMapViewport viewport) {
        if (viewport.pixelsPerChunk() >= 64.0D) return 3;
        if (viewport.pixelsPerChunk() >= 22.0D) return 2;
        return 1;
    }
}
