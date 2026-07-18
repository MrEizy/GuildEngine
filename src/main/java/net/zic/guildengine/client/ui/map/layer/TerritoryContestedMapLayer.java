package net.zic.guildengine.client.ui.map.layer;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.map.TerritoryMapColors;
import net.zic.guildengine.client.ui.map.TerritoryMapLayer;
import net.zic.guildengine.client.ui.map.TerritoryMapLayerType;
import net.zic.guildengine.client.ui.map.TerritoryMapRenderContext;
import net.zic.guildengine.client.ui.map.TerritoryMapViewport;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

public final class TerritoryContestedMapLayer implements TerritoryMapLayer {

    @Override
    public int priority() {
        return 180;
    }

    @Override
    public boolean visible(TerritoryMapRenderContext context) {
        return context.layerEnabled(TerritoryMapLayerType.CONTESTED);
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, TerritoryMapRenderContext context) {
        for (OrganizationDashboardPayload.TerritoryMapChunkView chunk : context.chunks()) {
            if (!chunk.contested()) {
                continue;
            }
            drawPattern(graphics, context, chunk);
        }
    }

    private void drawPattern(
            GuiGraphicsExtractor graphics,
            TerritoryMapRenderContext context,
            OrganizationDashboardPayload.TerritoryMapChunkView chunk
    ) {
        TerritoryMapViewport viewport = context.viewport();
        int left = viewport.chunkLeft(chunk.chunkX());
        int top = viewport.chunkTop(chunk.chunkZ());
        int right = viewport.chunkRight(chunk.chunkX());
        int bottom = viewport.chunkBottom(chunk.chunkZ());
        if (!viewport.intersects(left, top, right, bottom)) {
            return;
        }

        int size = Math.max(1, Math.min(right - left, bottom - top));
        int step = Math.max(3, size / 4);
        int color = TerritoryMapColors.withAlpha(GuildEngineTheme.GOLD, size <= 8 ? 145 : 106);
        for (int offset = -size; offset < size * 2; offset += step) {
            for (int x = left; x < right; x++) {
                int y = top + offset + x - left;
                if (y >= top && y < bottom) {
                    context.fillClipped(graphics, x, y, x + 1, y + 1, color);
                }
            }
        }
    }
}
