package net.zic.guildengine.client.ui.map.layer;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.zic.guildengine.client.map.GuildMapColors;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.map.GuildMapLayer;
import net.zic.guildengine.client.ui.map.GuildMapRenderContext;
import net.zic.guildengine.network.payload.GuildMapOverlayPayload;

public final class GuildMapTerritoryLayer implements GuildMapLayer {

    @Override
    public void render(GuiGraphicsExtractor graphics, GuildMapRenderContext context) {
        GuildMapOverlayPayload payload = context.overlay();
        if (!context.showTerritories() || payload == null) {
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

            int alpha = context.showInfluence()
                    ? 38 + chunk.influenceStrength() * 70 / 1000
                    : 62;
            int color = GuildMapColors.withAlpha(GuildMapColors.territoryColor(chunk), alpha);
            graphics.fill(left, top, right, bottom, color);
            if (chunk.contested()) {
                drawContested(graphics, left, top, right, bottom);
            }
            drawBoundary(graphics, context, chunk, left, top, right, bottom);
        }
    }

    private static void drawBoundary(
            GuiGraphicsExtractor graphics,
            GuildMapRenderContext context,
            GuildMapOverlayPayload.ChunkOverlayView chunk,
            int left,
            int top,
            int right,
            int bottom
    ) {
        int color = GuildMapColors.withAlpha(GuildMapColors.territoryColor(chunk), 210);
        if (!sameOrganization(chunk, context.chunkAt(chunk.chunkX() - 1, chunk.chunkZ()))) {
            graphics.fill(left, top, left + 1, bottom, color);
        }
        if (!sameOrganization(chunk, context.chunkAt(chunk.chunkX() + 1, chunk.chunkZ()))) {
            graphics.fill(right - 1, top, right, bottom, color);
        }
        if (!sameOrganization(chunk, context.chunkAt(chunk.chunkX(), chunk.chunkZ() - 1))) {
            graphics.fill(left, top, right, top + 1, color);
        }
        if (!sameOrganization(chunk, context.chunkAt(chunk.chunkX(), chunk.chunkZ() + 1))) {
            graphics.fill(left, bottom - 1, right, bottom, color);
        }
    }

    private static boolean sameOrganization(
            GuildMapOverlayPayload.ChunkOverlayView first,
            GuildMapOverlayPayload.ChunkOverlayView second
    ) {
        return second != null && first.organizationName().equals(second.organizationName());
    }

    private static void drawContested(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom) {
        int color = GuildMapColors.withAlpha(GuildEngineTheme.GOLD, 92);
        for (int x = left - (bottom - top); x < right; x += 8) {
            for (int offset = 0; offset < Math.max(1, bottom - top); offset++) {
                int px = x + offset;
                int py = top + offset;
                if (px >= left && px < right && py >= top && py < bottom) {
                    graphics.fill(px, py, px + 1, py + 1, color);
                }
            }
        }
    }
}
