package net.zic.guildengine.client.ui.map.layer;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.zic.guildengine.client.map.GuildMapTileKey;
import net.zic.guildengine.client.map.GuildMapTileStore;
import net.zic.guildengine.client.map.GuildMapTextureCache;
import net.zic.guildengine.client.ui.map.GuildMapLayer;
import net.zic.guildengine.client.ui.map.GuildMapRenderContext;

public final class GuildMapTerrainLayer implements GuildMapLayer {

    private static final int FOG_BASE = 0xFF182028;
    private static final int FOG_LINE = 0x111F2A34;

    @Override
    public void render(GuiGraphicsExtractor graphics, GuildMapRenderContext context) {
        graphics.fill(0, 0, context.width(), context.height(), FOG_BASE);
        int lod = chooseLod(context.camera().pixelsPerBlock());
        int span = GuildMapTileStore.TILE_PIXELS << lod;
        int minimumTileX = Math.floorDiv(context.camera().minimumVisibleBlockX(context.width()), span);
        int maximumTileX = Math.floorDiv(context.camera().maximumVisibleBlockX(context.width()), span);
        int minimumTileZ = Math.floorDiv(context.camera().minimumVisibleBlockZ(context.height()), span);
        int maximumTileZ = Math.floorDiv(context.camera().maximumVisibleBlockZ(context.height()), span);

        for (int tileZ = minimumTileZ; tileZ <= maximumTileZ; tileZ++) {
            for (int tileX = minimumTileX; tileX <= maximumTileX; tileX++) {
                drawTile(graphics, context, new GuildMapTileKey(context.dimensionId(), lod, tileX, tileZ));
            }
        }

        for (int y = 0; y < context.height(); y += 24) {
            graphics.fill(0, y, context.width(), Math.min(context.height(), y + 1), FOG_LINE);
        }
    }

    private void drawTile(GuiGraphicsExtractor graphics, GuildMapRenderContext context, GuildMapTileKey key) {
        Identifier texture = GuildMapTextureCache.textureFor(key);
        if (texture == null) {
            return;
        }

        int left = context.blockScreenX(key.minimumBlockX());
        int top = context.blockScreenY(key.minimumBlockZ());
        int right = context.blockScreenX(key.minimumBlockX() + key.worldSpan());
        int bottom = context.blockScreenY(key.minimumBlockZ() + key.worldSpan());
        int width = Math.max(1, right - left);
        int height = Math.max(1, bottom - top);
        graphics.blit(
                RenderPipelines.GUI_TEXTURED,
                texture,
                left,
                top,
                0.0F,
                0.0F,
                width,
                height,
                GuildMapTileStore.TILE_PIXELS,
                GuildMapTileStore.TILE_PIXELS,
                GuildMapTileStore.TILE_PIXELS,
                GuildMapTileStore.TILE_PIXELS
        );
    }

    private static int chooseLod(double pixelsPerBlock) {
        if (pixelsPerBlock >= 0.75D) return 0;
        if (pixelsPerBlock >= 0.375D) return 1;
        if (pixelsPerBlock >= 0.1875D) return 2;
        if (pixelsPerBlock >= 0.09375D) return 3;
        return GuildMapTileStore.MAX_LOD;
    }
}
