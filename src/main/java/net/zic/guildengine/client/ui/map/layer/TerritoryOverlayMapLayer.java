package net.zic.guildengine.client.ui.map.layer;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.zic.guildengine.client.ui.map.TerritoryMapColors;
import net.zic.guildengine.client.ui.map.TerritoryMapLayer;
import net.zic.guildengine.client.ui.map.TerritoryMapLayerType;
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
        return context.layerEnabled(TerritoryMapLayerType.CLAIMS);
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
            int right = viewport.chunkRight(chunk.chunkX());
            int bottom = viewport.chunkBottom(chunk.chunkZ());

            if (!viewport.intersects(left, top, right, bottom)) {
                continue;
            }

            int alpha = chunk.anchorChunk() ? 112 : 76;
            if (viewport.pixelsPerChunk() <= 12.0D) {
                alpha += 12;
            }
            context.fillClipped(
                    graphics,
                    left,
                    top,
                    right,
                    bottom,
                    TerritoryMapColors.withAlpha(context.territoryColor(chunk), alpha)
            );
        }
    }
}
