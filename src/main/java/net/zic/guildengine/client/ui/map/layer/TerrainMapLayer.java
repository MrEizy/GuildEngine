package net.zic.guildengine.client.ui.map.layer;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.zic.guildengine.client.ui.TerritoryAtlasTerrainCache;
import net.zic.guildengine.client.ui.map.TerritoryMapColors;
import net.zic.guildengine.client.ui.map.TerritoryMapLayer;
import net.zic.guildengine.client.ui.map.TerritoryMapMode;
import net.zic.guildengine.client.ui.map.TerritoryMapRenderContext;
import net.zic.guildengine.client.ui.map.TerritoryMapViewport;
import net.zic.guildengine.client.ui.map.tile.TerritoryMapTile;
import net.zic.guildengine.client.ui.map.tile.TerritoryMapTileCache;
import net.zic.guildengine.client.ui.map.tile.TerritoryMapTileCell;

import java.util.List;

public final class TerrainMapLayer implements TerritoryMapLayer {

    private static final int EMPTY_COLOR = 0xFF121A23;
    private static final int FOG_COLOR = 0xFF26333D;
    private static final int CHARTED_FOG_COLOR = 0xFF1B2730;

    @Override
    public int priority() {
        return 0;
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, TerritoryMapRenderContext context) {
        TerritoryMapViewport viewport = context.viewport();
        int minimumTileX = Math.floorDiv(viewport.minimumVisibleChunkX(), TerritoryMapTile.SIZE_CHUNKS);
        int maximumTileX = Math.floorDiv(viewport.maximumVisibleChunkX(), TerritoryMapTile.SIZE_CHUNKS);
        int minimumTileZ = Math.floorDiv(viewport.minimumVisibleChunkZ(), TerritoryMapTile.SIZE_CHUNKS);
        int maximumTileZ = Math.floorDiv(viewport.maximumVisibleChunkZ(), TerritoryMapTile.SIZE_CHUNKS);

        for (int tileZ = minimumTileZ; tileZ <= maximumTileZ; tileZ++) {
            for (int tileX = minimumTileX; tileX <= maximumTileX; tileX++) {
                renderTile(graphics, context, tileX, tileZ);
            }
        }
    }

    private void renderTile(
            GuiGraphicsExtractor graphics,
            TerritoryMapRenderContext context,
            int tileX,
            int tileZ
    ) {
        TerritoryMapViewport viewport = context.viewport();
        TerritoryMapTile tile = TerritoryMapTileCache.tile(
                context.payload().territoryMapDimensionId(),
                tileX,
                tileZ
        );
        int minimumChunkX = tileX * TerritoryMapTile.SIZE_CHUNKS;
        int minimumChunkZ = tileZ * TerritoryMapTile.SIZE_CHUNKS;

        for (int localZ = 0; localZ < TerritoryMapTile.SIZE_CHUNKS; localZ++) {
            for (int localX = 0; localX < TerritoryMapTile.SIZE_CHUNKS; localX++) {
                int chunkX = minimumChunkX + localX;
                int chunkZ = minimumChunkZ + localZ;
                int left = viewport.chunkLeft(chunkX);
                int top = viewport.chunkTop(chunkZ);
                int size = viewport.chunkPixelSize();
                int right = left + size;
                int bottom = top + size;

                if (!viewport.intersects(left, top, right, bottom)) {
                    continue;
                }

                TerritoryMapTileCell cell = tile == null ? null : tile.cell(chunkX, chunkZ);
                if (cell == null || !cell.explored()) {
                    drawUnexploredFog(graphics, context, chunkX, chunkZ, left, top, right, bottom);
                } else if (cell.terrain() == null) {
                    drawChartedFog(graphics, context, chunkX, chunkZ, left, top, right, bottom);
                } else {
                    drawTerrain(graphics, context, chunkX, chunkZ, left, top, right, bottom, size, cell.terrain());
                }

                context.fillClipped(graphics, left, top, right, top + 1, 0x18000000);
                context.fillClipped(graphics, left, top, left + 1, bottom, 0x14000000);
            }
        }
    }

    private void drawTerrain(
            GuiGraphicsExtractor graphics,
            TerritoryMapRenderContext context,
            int chunkX,
            int chunkZ,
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
                drawChartedFog(graphics, context, chunkX, chunkZ, left, top, right, bottom);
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

    private void drawUnexploredFog(
            GuiGraphicsExtractor graphics,
            TerritoryMapRenderContext context,
            int chunkX,
            int chunkZ,
            int left,
            int top,
            int right,
            int bottom
    ) {
        int variation = Math.floorMod(mix(chunkX, chunkZ), 17) - 8;
        int color = adjustFog(FOG_COLOR, variation);
        context.fillClipped(graphics, left, top, right, bottom, color);
        drawFogTexture(graphics, context, chunkX, chunkZ, left, top, right, bottom, 0x12000000, 0x0AFFFFFF);
        drawExplorationFeather(graphics, context, chunkX, chunkZ, left, top, right, bottom);
    }

    private void drawChartedFog(
            GuiGraphicsExtractor graphics,
            TerritoryMapRenderContext context,
            int chunkX,
            int chunkZ,
            int left,
            int top,
            int right,
            int bottom
    ) {
        int variation = Math.floorMod(mix(chunkX, chunkZ), 11) - 5;
        context.fillClipped(graphics, left, top, right, bottom, adjustFog(CHARTED_FOG_COLOR, variation));
        drawFogTexture(graphics, context, chunkX, chunkZ, left, top, right, bottom, 0x0C000000, 0x08FFFFFF);
    }

    private void drawFogTexture(
            GuiGraphicsExtractor graphics,
            TerritoryMapRenderContext context,
            int chunkX,
            int chunkZ,
            int left,
            int top,
            int right,
            int bottom,
            int dark,
            int light
    ) {
        int phaseY = Math.floorMod(mix(chunkX, chunkZ), 5);
        int phaseX = Math.floorMod(mix(chunkZ, chunkX), 7);
        for (int y = top + phaseY; y < bottom; y += 5) {
            context.fillClipped(graphics, left, y, right, Math.min(bottom, y + 1), dark);
        }
        for (int x = left + phaseX; x < right; x += 7) {
            context.fillClipped(graphics, x, top, Math.min(right, x + 1), bottom, light);
        }
    }

    private void drawExplorationFeather(
            GuiGraphicsExtractor graphics,
            TerritoryMapRenderContext context,
            int chunkX,
            int chunkZ,
            int left,
            int top,
            int right,
            int bottom
    ) {
        int depth = Math.max(1, Math.min(4, context.viewport().chunkPixelSize() / 4));
        if (context.explored(chunkX - 1, chunkZ)) {
            drawVerticalFeather(graphics, context, left, top, bottom, depth, true);
        }
        if (context.explored(chunkX + 1, chunkZ)) {
            drawVerticalFeather(graphics, context, right, top, bottom, depth, false);
        }
        if (context.explored(chunkX, chunkZ - 1)) {
            drawHorizontalFeather(graphics, context, top, left, right, depth, true);
        }
        if (context.explored(chunkX, chunkZ + 1)) {
            drawHorizontalFeather(graphics, context, bottom, left, right, depth, false);
        }
    }

    private void drawVerticalFeather(
            GuiGraphicsExtractor graphics,
            TerritoryMapRenderContext context,
            int edge,
            int top,
            int bottom,
            int depth,
            boolean fromLeft
    ) {
        for (int index = 0; index < depth; index++) {
            int alpha = Math.max(10, 54 - index * 12);
            int x = fromLeft ? edge + index : edge - index - 1;
            context.fillClipped(graphics, x, top, x + 1, bottom, alpha << 24 | 0x00C8D5D8);
        }
    }

    private void drawHorizontalFeather(
            GuiGraphicsExtractor graphics,
            TerritoryMapRenderContext context,
            int edge,
            int left,
            int right,
            int depth,
            boolean fromTop
    ) {
        for (int index = 0; index < depth; index++) {
            int alpha = Math.max(10, 54 - index * 12);
            int y = fromTop ? edge + index : edge - index - 1;
            context.fillClipped(graphics, left, y, right, y + 1, alpha << 24 | 0x00C8D5D8);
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

    private static int adjustFog(int color, int amount) {
        int red = Math.max(0, Math.min(255, ((color >> 16) & 0xFF) + amount));
        int green = Math.max(0, Math.min(255, ((color >> 8) & 0xFF) + amount));
        int blue = Math.max(0, Math.min(255, (color & 0xFF) + amount));
        return 0xFF000000 | red << 16 | green << 8 | blue;
    }

    private static int mix(int x, int z) {
        int value = x * 73428767 ^ z * 912931;
        value ^= value >>> 13;
        value *= 1274126177;
        return value ^ value >>> 16;
    }
}
