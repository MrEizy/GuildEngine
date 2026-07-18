package net.zic.guildengine.client.ui.map.layer;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.map.TerritoryMapLayer;
import net.zic.guildengine.client.ui.map.TerritoryMapMode;
import net.zic.guildengine.client.ui.map.TerritoryMapRenderContext;
import net.zic.guildengine.client.ui.map.TerritoryMapViewport;
import net.zic.guildengine.client.ui.widgets.EmblemDisplay;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

public final class TerritoryMarkerMapLayer implements TerritoryMapLayer {

    @Override
    public int priority() {
        return 500;
    }

    @Override
    public boolean visible(TerritoryMapRenderContext context) {
        return context.mode() != TerritoryMapMode.TERRAIN;
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, TerritoryMapRenderContext context) {
        TerritoryMapViewport viewport = context.viewport();

        for (OrganizationDashboardPayload.TerritoryMapChunkView chunk : context.chunks()) {
            int left = viewport.chunkLeft(chunk.chunkX());
            int top = viewport.chunkTop(chunk.chunkZ());
            int size = viewport.chunkPixelSize();

            if (!viewport.intersects(left, top, left + size, top + size)) {
                continue;
            }

            if (chunk.anchorChunk()) {
                drawStandard(graphics, context, chunk, left, top, size);
            }
            if (chunk.influenceCount() > 1) {
                context.fillClipped(graphics, left + 2, top + 2, left + Math.min(size - 2, 8), top + 3, GuildEngineTheme.GOLD_MUTED);
                context.fillClipped(graphics, left + 2, top + 2, left + 3, top + Math.min(size - 2, 8), GuildEngineTheme.GOLD_MUTED);
            }
        }
    }

    private void drawStandard(
            GuiGraphicsExtractor graphics,
            TerritoryMapRenderContext context,
            OrganizationDashboardPayload.TerritoryMapChunkView chunk,
            int left,
            int top,
            int size
    ) {
        int markerSize = context.mode() == TerritoryMapMode.STANDARDS
                ? Math.max(5, Math.min(size - 1, 17))
                : Math.max(4, Math.min(size - 2, 13));
        int markerX = left + Math.max(1, (size - markerSize) / 2);
        int markerY = top + Math.max(1, (size - markerSize) / 2);

        if (markerX >= 0
                && markerY >= 0
                && markerX + markerSize <= context.viewport().width()
                && markerY + markerSize <= context.viewport().height()) {
            EmblemDisplay.drawMarker(graphics, chunk.emblem().toEmblem(), markerX, markerY, markerSize);
        }
    }
}
