package net.zic.guildengine.client.ui.map.layer;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.zic.guildengine.client.map.GuildMapColors;
import net.zic.guildengine.client.ui.map.GuildMapLayer;
import net.zic.guildengine.client.ui.map.GuildMapRenderContext;
import net.zic.guildengine.network.payload.GuildMapOverlayPayload;

public final class GuildMapInfluenceLayer implements GuildMapLayer {

    @Override
    public void render(GuiGraphicsExtractor graphics, GuildMapRenderContext context) {
        GuildMapOverlayPayload payload = context.overlay();
        if (!context.showInfluence() || payload == null) {
            return;
        }

        for (GuildMapOverlayPayload.ChunkOverlayView chunk : payload.chunks()) {
            int left = context.chunkLeft(chunk.chunkX());
            int top = context.chunkTop(chunk.chunkZ());
            int right = context.chunkRight(chunk.chunkX());
            int bottom = context.chunkBottom(chunk.chunkZ());
            if (right < 0 || bottom < 0 || left > context.width() || top > context.height()) {
                continue;
            }

            int alpha = 12 + chunk.influenceStrength() * 72 / 1000;
            graphics.fill(
                    left,
                    top,
                    right,
                    bottom,
                    GuildMapColors.withAlpha(GuildMapColors.territoryColor(chunk), alpha)
            );
        }
    }
}
