package net.zic.guildengine.client.ui.map.layer;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.map.TerritoryMapLayer;
import net.zic.guildengine.client.ui.map.TerritoryMapRenderContext;
import net.zic.guildengine.client.ui.map.TerritoryMapViewport;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

public final class PlayerMapLayer implements TerritoryMapLayer {

    @Override
    public int priority() {
        return 700;
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, TerritoryMapRenderContext context) {
        TerritoryMapViewport viewport = context.viewport();

        for (OrganizationDashboardPayload.TerritoryMapChunkView chunk : context.chunks()) {
            if (!chunk.playerChunk()) {
                continue;
            }

            int centerX = viewport.chunkCenterX(chunk.chunkX());
            int centerY = viewport.chunkCenterY(chunk.chunkZ());
            context.fillClipped(graphics, centerX - 1, centerY - 6, centerX + 2, centerY + 7, GuildEngineTheme.JADE);
            context.fillClipped(graphics, centerX - 6, centerY - 1, centerX + 7, centerY + 2, GuildEngineTheme.JADE);
            context.fillClipped(graphics, centerX - 2, centerY - 2, centerX + 3, centerY + 3, 0xFFFFFFFF);
            return;
        }
    }
}
