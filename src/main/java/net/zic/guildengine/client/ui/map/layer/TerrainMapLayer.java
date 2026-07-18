package net.zic.guildengine.client.ui.map.layer;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.zic.guildengine.client.ui.TerritoryAtlasTerrainCache;
import net.zic.guildengine.client.ui.map.TerritoryMapColors;
import net.zic.guildengine.client.ui.map.TerritoryMapLayer;
import net.zic.guildengine.client.ui.map.TerritoryMapLayerType;
import net.zic.guildengine.client.ui.map.TerritoryMapRenderContext;
import net.zic.guildengine.client.ui.map.TerritoryMapViewport;
import net.zic.guildengine.client.ui.map.tile.TerritoryMapTileCell;
import net.zic.guildengine.client.ui.map.tile.TerritoryMapTileSelection;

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
    public boolean visible(TerritoryMapRenderContext context) {
        return context.layerEnabled(TerritoryMapLayerType.TERRAIN)
                || context.layerEnabled(TerritoryMapLayerType.FOG);
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, TerritoryMapRenderContext context) {
        TerritoryMapViewport viewport = context.viewport();
        for (int chunkZ = viewport.minimumVisibleChunkZ(); chunkZ <= viewport.maximumVisibleChunkZ(); chunkZ++) {
            for (int chunkX = viewport.minimumVisibleChunkX(); chunkX <= viewport.maximumVisibleChunkX(); chunkX++) {
                renderChunk(graphics, context, chunkX, chunkZ);
            }
        }
    }

    private void renderChunk(
            GuiGraphicsExtractor graphics,
            TerritoryMapRenderContext context,
            int chunkX,
            int chunkZ
    ) {
        TerritoryMapViewport viewport = context.viewport();
        int left = viewport.chunkLeft(chunkX);
        int top = viewport.chunkTop(chunkZ);
        int right = viewport.chunkRight(chunkX);
        int bottom = viewport.chunkBottom(chunkZ);
        if (!viewport.intersects(left, top, right, bottom)) {
            return;
        }

        TerritoryMapTileSelection selection = context.tileSelection(chunkX, chunkZ);
        TerritoryMapTileCell primary = selection.primary();
        boolean fogEnabled = context.layerEnabled(TerritoryMapLayerType.FOG);
        boolean terrainEnabled = context.layerEnabled(TerritoryMapLayerType.TERRAIN);

        if (primary == null || !primary.explored()) {
            if (fogEnabled) {
                drawUnexploredFog(graphics, context, chunkX, chunkZ, left, top, right, bottom);
            }
            return;
        }

        if (!terrainEnabled) {
            context.fillClipped(graphics, left, top, right, bottom, EMPTY_COLOR);
            return;
        }

        if (primary.terrain() == null) {
            if (fogEnabled) {
                drawChartedFog(graphics, context, chunkX, chunkZ, left, top, right, bottom);
            }
            return;
        }

        TerritoryMapTileCell fallback = selection.fallback();
        if (fallback != null && fallback.terrain() != null && selection.blend() < 1.0F) {
            drawTerrain(graphics, context, chunkX, chunkZ, left, top, right, bottom, fallback.terrain(), 255);
            drawTerrain(
                    graphics,
                    context,
                    chunkX,
                    chunkZ,
                    left,
                    top,
                    right,
                    bottom,
                    primary.terrain(),
                    Math.max(0, Math.min(255, Math.round(selection.blend() * 255.0F)))
            );
        } else {
            drawTerrain(graphics, context, chunkX, chunkZ, left, top, right, bottom, primary.terrain(), 255);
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
            TerritoryAtlasTerrainCache.Terrain terrain,
            int opacity
    ) {
        List<Integer> pixels = terrain.pixels();

        if (!hasVisiblePixels(pixels)) {
            if (terrain.loaded() || terrain.color() != 0) {
                int color = terrain.color() == 0 ? EMPTY_COLOR : TerritoryMapColors.opaque(terrain.color());
                if (!terrain.loaded()) {
                    color = TerritoryMapColors.darken(color, 34);
                }
                context.fillClipped(
                        graphics,
                        left,
                        top,
                        right,
                        bottom,
                        TerritoryMapColors.withAlpha(modeAdjusted(color, context), opacity)
                );
            } else if (context.layerEnabled(TerritoryMapLayerType.FOG)) {
                drawChartedFog(graphics, context, chunkX, chunkZ, left, top, right, bottom);
            }
            return;
        }

        drawSamples(graphics, context, left, top, right, bottom, terrain, pixels, opacity);
    }

    private void drawSamples(
            GuiGraphicsExtractor graphics,
            TerritoryMapRenderContext context,
            int left,
            int top,
            int right,
            int bottom,
            TerritoryAtlasTerrainCache.Terrain terrain,
            List<Integer> pixels,
            int opacity
    ) {
        int samples = TerritoryAtlasTerrainCache.sampleCount(pixels.size());
        int width = Math.max(1, right - left);
        int height = Math.max(1, bottom - top);
        int index = 0;

        for (int sampleZ = 0; sampleZ < samples; sampleZ++) {
            int sampleTop = top + sampleZ * height / samples;
            int sampleBottom = top + (sampleZ + 1) * height / samples;

            for (int sampleX = 0; sampleX < samples; sampleX++) {
                int sampleLeft = left + sampleX * width / samples;
                int sampleRight = left + (sampleX + 1) * width / samples;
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
                        TerritoryMapColors.withAlpha(modeAdjusted(color, context), opacity)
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
        int depth = Math.max(1, Math.min(5, context.viewport().chunkPixelSize() / 5));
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
            int alpha = Math.max(10, 54 - index * 10);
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
            int alpha = Math.max(10, 54 - index * 10);
            int y = fromTop ? edge + index : edge - index - 1;
            context.fillClipped(graphics, left, y, right, y + 1, alpha << 24 | 0x00C8D5D8);
        }
    }

    private static int modeAdjusted(int color, TerritoryMapRenderContext context) {
        if (context.layerEnabled(TerritoryMapLayerType.INFLUENCE)) {
            return TerritoryMapColors.darken(color, 20);
        }
        if (context.layerEnabled(TerritoryMapLayerType.CLAIMS)) {
            return TerritoryMapColors.darken(color, 9);
        }
        if (context.layerEnabled(TerritoryMapLayerType.STANDARDS)) {
            return TerritoryMapColors.darken(color, 4);
        }
        return color;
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
