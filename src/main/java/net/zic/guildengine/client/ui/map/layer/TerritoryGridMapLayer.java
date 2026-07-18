package net.zic.guildengine.client.ui.map.layer;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.zic.guildengine.client.ui.map.TerritoryMapLayer;
import net.zic.guildengine.client.ui.map.TerritoryMapLayerType;
import net.zic.guildengine.client.ui.map.TerritoryMapRenderContext;
import net.zic.guildengine.client.ui.map.TerritoryMapViewport;

public final class TerritoryGridMapLayer implements TerritoryMapLayer {

    @Override
    public int priority() {
        return 60;
    }

    @Override
    public boolean visible(TerritoryMapRenderContext context) {
        return context.layerEnabled(TerritoryMapLayerType.GRID)
                && context.viewport().pixelsPerChunk() >= 7.0D;
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, TerritoryMapRenderContext context) {
        TerritoryMapViewport viewport = context.viewport();
        int color = viewport.pixelsPerChunk() >= 32.0D ? 0x26000000 : 0x16000000;
        for (int chunkX = viewport.minimumVisibleChunkX(); chunkX <= viewport.maximumVisibleChunkX(); chunkX++) {
            int x = viewport.chunkLeft(chunkX);
            context.fillClipped(graphics, x, 0, x + 1, viewport.height(), color);
        }
        for (int chunkZ = viewport.minimumVisibleChunkZ(); chunkZ <= viewport.maximumVisibleChunkZ(); chunkZ++) {
            int y = viewport.chunkTop(chunkZ);
            context.fillClipped(graphics, 0, y, viewport.width(), y + 1, color);
        }
    }
}
