package net.zic.guildengine.client.ui.map.layer;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.map.TerritoryMapColors;
import net.zic.guildengine.client.ui.map.TerritoryMapLayer;
import net.zic.guildengine.client.ui.map.TerritoryMapMode;
import net.zic.guildengine.client.ui.map.TerritoryMapRenderContext;
import net.zic.guildengine.client.ui.map.TerritoryMapViewport;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

public final class TerritoryOverlayMapLayer implements TerritoryMapLayer {

    @Override
    public int priority() {
        return 100;
    }

    @Override
    public boolean visible(TerritoryMapRenderContext context) {
        return context.mode() != TerritoryMapMode.TERRAIN;
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, TerritoryMapRenderContext context) {
        TerritoryMapViewport viewport = context.viewport();

        for (OrganizationDashboardPayload.TerritoryMapChunkView chunk : context.chunks()) {
            if ("NONE".equals(chunk.relationshipId())) {
                continue;
            }

            int left = viewport.chunkLeft(chunk.chunkX());
            int top = viewport.chunkTop(chunk.chunkZ());
            int size = viewport.chunkPixelSize();
            int right = left + size;
            int bottom = top + size;

            if (!viewport.intersects(left, top, right, bottom)) {
                continue;
            }

            int color = context.territoryColor(chunk);
            int alpha = overlayAlpha(context.mode(), chunk);
            context.fillClipped(graphics, left, top, right, bottom, TerritoryMapColors.withAlpha(color, alpha));

            if (context.mode() == TerritoryMapMode.INFLUENCE && chunk.influenceCount() > 1) {
                drawOverlapPattern(graphics, context, left, top, right, bottom);
            }
        }
    }

    private static int overlayAlpha(
            TerritoryMapMode mode,
            OrganizationDashboardPayload.TerritoryMapChunkView chunk
    ) {
        return switch (mode) {
            case TERRAIN -> 0;
            case POLITICAL -> chunk.anchorChunk() ? 104 : 72;
            case INFLUENCE -> Math.max(38, Math.min(150, 30 + chunk.influenceStrength() * 120 / 1000));
            case STANDARDS -> chunk.anchorChunk() ? 74 : 24;
        };
    }

    private void drawOverlapPattern(
            GuiGraphicsExtractor graphics,
            TerritoryMapRenderContext context,
            int left,
            int top,
            int right,
            int bottom
    ) {
        int step = Math.max(4, context.viewport().chunkPixelSize() / 3);
        for (int offset = -context.viewport().chunkPixelSize(); offset < context.viewport().chunkPixelSize() * 2; offset += step) {
            for (int x = left; x < right; x++) {
                int y = top + offset + (x - left);
                if (y >= top && y < bottom) {
                    context.fillClipped(graphics, x, y, x + 1, y + 1, TerritoryMapColors.withAlpha(GuildEngineTheme.GOLD, 92));
                }
            }
        }
    }
}
