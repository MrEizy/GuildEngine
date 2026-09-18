package net.zic.guildengine.client.ui.map.layer;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.zic.guildengine.client.ui.map.GuildMapLayer;
import net.zic.guildengine.client.ui.map.GuildMapRenderContext;

public final class GuildMapGridLayer implements GuildMapLayer {

    private static final int GRID_COLOR = 0x3AFFFFFF;
    private static final int REGION_COLOR = 0x62FFFFFF;

    @Override
    public void render(GuiGraphicsExtractor graphics, GuildMapRenderContext context) {
        if (!context.showGrid() || context.camera().pixelsPerBlock() * 16.0D < 7.0D) {
            return;
        }

        int minimumChunkX = Math.floorDiv(context.camera().minimumVisibleBlockX(context.width()), 16) - 1;
        int maximumChunkX = Math.floorDiv(context.camera().maximumVisibleBlockX(context.width()), 16) + 1;
        int minimumChunkZ = Math.floorDiv(context.camera().minimumVisibleBlockZ(context.height()), 16) - 1;
        int maximumChunkZ = Math.floorDiv(context.camera().maximumVisibleBlockZ(context.height()), 16) + 1;

        for (int chunkX = minimumChunkX; chunkX <= maximumChunkX; chunkX++) {
            int x = context.chunkLeft(chunkX);
            int color = Math.floorMod(chunkX, 32) == 0 ? REGION_COLOR : GRID_COLOR;
            graphics.fill(x, 0, x + 1, context.height(), color);
        }
        for (int chunkZ = minimumChunkZ; chunkZ <= maximumChunkZ; chunkZ++) {
            int y = context.chunkTop(chunkZ);
            int color = Math.floorMod(chunkZ, 32) == 0 ? REGION_COLOR : GRID_COLOR;
            graphics.fill(0, y, context.width(), y + 1, color);
        }
    }
}
