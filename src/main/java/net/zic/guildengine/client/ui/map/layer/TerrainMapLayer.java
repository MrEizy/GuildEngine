package net.zic.guildengine.client.ui.map.layer;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.zic.guildengine.client.ui.TerritoryAtlasTerrainCache;
import net.zic.guildengine.client.ui.map.TerritoryMapColors;
import net.zic.guildengine.client.ui.map.TerritoryMapLayer;
import net.zic.guildengine.client.ui.map.TerritoryMapMode;
import net.zic.guildengine.client.ui.map.TerritoryMapRenderContext;
import net.zic.guildengine.client.ui.map.TerritoryMapViewport;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

import java.util.List;

public final class TerrainMapLayer implements TerritoryMapLayer {

    private static final int EMPTY_COLOR = 0xFF121A23;
    private static final int FOG_COLOR = 0xFF26333D;

    @Override
    public int priority() {
        return 0;
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, TerritoryMapRenderContext context) {
        TerritoryMapViewport viewport = context.viewport();

        for (int chunkZ = viewport.minimumVisibleChunkZ(); chunkZ <= viewport.maximumVisibleChunkZ(); chunkZ++) {
            for (int chunkX = viewport.minimumVisibleChunkX(); chunkX <= viewport.maximumVisibleChunkX(); chunkX++) {
                int left = viewport.chunkLeft(chunkX);
                int top = viewport.chunkTop(chunkZ);
                int size = viewport.chunkPixelSize();
                int right = left + size;
                int bottom = top + size;

                if (!viewport.intersects(left, top, right, bottom)) {
                    continue;
                }

                OrganizationDashboardPayload.TerritoryMapChunkView chunk = context.chunkAt(chunkX, chunkZ);
                TerritoryAtlasTerrainCache.Terrain terrain = chunk == null
                        ? TerritoryAtlasTerrainCache.find(context.payload().territoryMapDimensionId(), chunkX, chunkZ)
                        : context.terrain(chunk);

                if (terrain == null) {
                    drawFog(graphics, context, left, top, right, bottom);
                } else {
                    drawTerrain(graphics, context, left, top, right, bottom, size, terrain);
                }

                context.fillClipped(graphics, left, top, right, top + 1, 0x18000000);
                context.fillClipped(graphics, left, top, left + 1, bottom, 0x14000000);
            }
        }
    }

    private void drawTerrain(
            GuiGraphicsExtractor graphics,
            TerritoryMapRenderContext context,
            int left,
            int top,
            int right,
            int bottom,
            int size,
            TerritoryAtlasTerrainCache.Terrain terrain
    ) {
        List<Integer> pixels = terrain.pixels();

        if (!hasVisiblePixels(pixels)) {
            if (terrain.loaded() || terrain.color() != 0) {
                int color = terrain.color() == 0 ? EMPTY_COLOR : TerritoryMapColors.opaque(terrain.color());
                if (!terrain.loaded()) {
                    color = TerritoryMapColors.darken(color, 34);
                }
                context.fillClipped(graphics, left, top, right, bottom, modeAdjusted(color, context.mode()));
            } else {
                drawFog(graphics, context, left, top, right, bottom);
            }
            return;
        }

        drawSamples(graphics, context, left, top, size, terrain, pixels);
    }

    private void drawSamples(
            GuiGraphicsExtractor graphics,
            TerritoryMapRenderContext context,
            int left,
            int top,
            int size,
            TerritoryAtlasTerrainCache.Terrain terrain,
            List<Integer> pixels
    ) {
        int samples = sampleCount(pixels.size());
        int index = 0;

        for (int sampleZ = 0; sampleZ < samples; sampleZ++) {
            int sampleTop = top + sampleZ * size / samples;
            int sampleBottom = top + (sampleZ + 1) * size / samples;

            for (int sampleX = 0; sampleX < samples; sampleX++) {
                int sampleLeft = left + sampleX * size / samples;
                int sampleRight = left + (sampleX + 1) * size / samples;
                int color = TerritoryMapColors.opaque(pixels.get(index++));
                if (!terrain.loaded()) {
                    color = TerritoryMapColors.darken(color, 34);
                }
                context.fillClipped(
                        graphics,
                        sampleLeft,
                        sampleTop,
                        sampleRight,
                        sampleBottom,
                        modeAdjusted(color, context.mode())
                );
            }
        }
    }

    private void drawFog(
            GuiGraphicsExtractor graphics,
            TerritoryMapRenderContext context,
            int left,
            int top,
            int right,
            int bottom
    ) {
        context.fillClipped(graphics, left, top, right, bottom, FOG_COLOR);

        for (int y = top; y < bottom; y += 4) {
            context.fillClipped(graphics, left, y, right, Math.min(bottom, y + 1), 0x14000000);
        }
        for (int x = left; x < right; x += 6) {
            context.fillClipped(graphics, x, top, Math.min(right, x + 1), bottom, 0x0EFFFFFF);
        }
    }

    private static int modeAdjusted(int color, TerritoryMapMode mode) {
        return switch (mode) {
            case TERRAIN -> color;
            case POLITICAL -> TerritoryMapColors.darken(color, 8);
            case INFLUENCE -> TerritoryMapColors.darken(color, 18);
            case STANDARDS -> TerritoryMapColors.darken(color, 28);
        };
    }

    private static int sampleCount(int pixelCount) {
        int sampleCount = (int) Math.sqrt(pixelCount);
        return sampleCount > 0 && sampleCount * sampleCount == pixelCount ? sampleCount : 1;
    }

    private static boolean hasVisiblePixels(List<Integer> pixels) {
        if (pixels == null || pixels.isEmpty()) {
            return false;
        }
        for (int color : pixels) {
            if ((color & 0x00FFFFFF) != 0) {
                return true;
            }
        }
        return false;
    }
}
