package net.zic.guildengine.client.ui.map.layer;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.map.TerritoryMapLayer;
import net.zic.guildengine.client.ui.map.TerritoryMapMode;
import net.zic.guildengine.client.ui.map.TerritoryMapRenderContext;
import net.zic.guildengine.client.ui.map.TerritoryMapViewport;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

public final class TerritoryBorderMapLayer implements TerritoryMapLayer {

    @Override
    public int priority() {
        return 200;
    }

    @Override
    public boolean visible(TerritoryMapRenderContext context) {
        return context.mode() != TerritoryMapMode.TERRAIN;
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, TerritoryMapRenderContext context) {
        for (OrganizationDashboardPayload.TerritoryMapChunkView chunk : context.chunks()) {
            if ("NONE".equals(chunk.relationshipId())) {
                continue;
            }

            int baseThickness = 2;
            int color = context.territoryColor(chunk);

            drawAreaEdges(graphics, context, chunk, 0xA8000000, baseThickness + 1, false);
            drawAreaEdges(graphics, context, chunk, color, baseThickness, false);

            if (!context.selectedAnchorId().isBlank()
                    && context.selectedAnchorId().equals(chunk.anchorId())) {
                drawAreaEdges(graphics, context, chunk, 0xD8000000, 4, true);
                drawAreaEdges(graphics, context, chunk, GuildEngineTheme.GOLD, 2, true);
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
        int right = left + viewport.chunkPixelSize();
        int bottom = top + viewport.chunkPixelSize();

        if (!viewport.intersects(left, top, right, bottom)) {
            return;
        }

        if (edgeVisible(context, chunk, context.chunkAt(chunk.chunkX() - 1, chunk.chunkZ()), selectedOnly)) {
            context.fillClipped(graphics, left, top, left + thickness, bottom, color);
        }
        if (edgeVisible(context, chunk, context.chunkAt(chunk.chunkX() + 1, chunk.chunkZ()), selectedOnly)) {
            context.fillClipped(graphics, right - thickness, top, right, bottom, color);
        }
        if (edgeVisible(context, chunk, context.chunkAt(chunk.chunkX(), chunk.chunkZ() - 1), selectedOnly)) {
            context.fillClipped(graphics, left, top, right, top + thickness, color);
        }
        if (edgeVisible(context, chunk, context.chunkAt(chunk.chunkX(), chunk.chunkZ() + 1), selectedOnly)) {
            context.fillClipped(graphics, left, bottom - thickness, right, bottom, color);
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
}
