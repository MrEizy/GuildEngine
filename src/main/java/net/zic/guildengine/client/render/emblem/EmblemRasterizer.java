package net.zic.guildengine.client.render.emblem;

import net.zic.guildengine.features.emblem.EmblemBackground;
import net.zic.guildengine.features.emblem.EmblemBorder;
import net.zic.guildengine.features.emblem.EmblemLayer;
import net.zic.guildengine.features.emblem.EmblemSymbol;
import net.zic.guildengine.features.emblem.OrganizationEmblem;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class EmblemRasterizer {

    public static final int DETAILED_CANVAS_SIZE = 96;
    public static final int MARKER_CANVAS_SIZE = 16;

    private static final int PANEL = 0xFF211D17;
    private static final int LAYER_FIELD = 0;
    private static final int LAYER_BORDER = 1;
    private static final int LAYER_BACKGROUND = 4;
    private static final int LAYER_SYMBOL_BASE = 10;

    private static final String[] STAR_GLYPH = {
            "........#........",
            "........#........",
            ".......###.......",
            ".......###.......",
            ".......###.......",
            "......#####......",
            "....#########....",
            "#################",
            "....#########....",
            "......#####......",
            ".......###.......",
            ".......###.......",
            ".......###.......",
            "........#........",
            "........#........",
            ".................",
            "................."
    };

    private static final String[] SWORD_GLYPH = {
            "........#........",
            ".......###.......",
            ".......###.......",
            ".......###.......",
            ".......###.......",
            ".......###.......",
            ".......###.......",
            ".......###.......",
            ".......###.......",
            "...###########...",
            "....#########....",
            ".......###.......",
            ".......###.......",
            ".......###.......",
            ".......###.......",
            ".......###.......",
            "................."
    };

    private static final String[] FLAME_GLYPH = {
            "..........#......",
            ".........##......",
            "........###......",
            ".......####..#...",
            "......#####.##...",
            ".....#########...",
            "....##########...",
            "...#########.....",
            "..##########.....",
            "..###########....",
            "...##########....",
            "....########.....",
            "....#######......",
            ".....######......",
            "......####.......",
            ".......##........",
            "........#........"
    };

    private static final String[] LEAF_GLYPH = {
            ".............#...",
            "...........###...",
            ".........#####...",
            ".......#######...",
            ".....#########...",
            "...###########...",
            "..############...",
            ".############....",
            ".###########.....",
            "..#########......",
            "...#######.......",
            "....#####........",
            ".....###.........",
            "......##.........",
            ".....##..........",
            "....##...........",
            "...#............."
    };

    private static final String[] SUN_GLYPH = {
            "........#........",
            "........#........",
            "....#...#...#....",
            ".....#######.....",
            "...###########...",
            "...###########...",
            "...###########...",
            ".###############.",
            "#################",
            ".###############.",
            "...###########...",
            "...###########...",
            "...###########...",
            ".....#######.....",
            "....#...#...#....",
            "........#........",
            "........#........"
    };

    private static final String[] LOTUS_GLYPH = {
            "........#........",
            ".......###.......",
            "......#####......",
            ".....#######.....",
            "..#...#####...#..",
            ".###..#####..###.",
            "#####.#####.#####",
            ".#####.###.#####.",
            "..#####.#.#####..",
            "...###########...",
            "....#########....",
            "..#############..",
            ".###############.",
            "..#############..",
            "....#########....",
            ".................",
            "................."
    };

    private static final String[] WINGS_GLYPH = {
            "#...............#",
            "###...........###",
            "#####.......#####",
            "#######...#######",
            ".######...######.",
            "..#####...#####..",
            "..#####...#####..",
            "...####...####...",
            "...####...####...",
            "....###...###....",
            "....###...###....",
            ".....##...##.....",
            ".....##...##.....",
            "......#...#......",
            ".................",
            ".................",
            "................."
    };

    private static final String[] HAMMER_GLYPH = {
            "..#############..",
            ".###############.",
            ".###############.",
            ".###############.",
            "..#############..",
            ".......###.......",
            ".......###.......",
            ".......###.......",
            ".......###.......",
            ".......###.......",
            ".......###.......",
            ".......###.......",
            ".......###.......",
            ".......###.......",
            "......#####......",
            ".......###.......",
            "................."
    };

    private static final String[] BOOK_GLYPH = {
            "...#####.#####...",
            "..######.######..",
            ".#######.#######.",
            ".#######.#######.",
            ".#######.#######.",
            ".#######.#######.",
            ".#######.#######.",
            ".#######.#######.",
            ".#######.#######.",
            ".#######.#######.",
            ".#######.#######.",
            ".#######.#######.",
            ".#######.#######.",
            "..######.######..",
            "...#####.#####...",
            ".......#.#.......",
            "........#........"
    };

    private EmblemRasterizer() {
    }

    public static EmblemRenderPlan flattenedDetailed(OrganizationEmblem emblem) {
        return flatten(detailed(emblem));
    }

    public static EmblemRenderPlan flattenedMarker(OrganizationEmblem emblem) {
        return flatten(marker(emblem));
    }

    public static EmblemRenderPlan detailed(OrganizationEmblem emblem) {
        Builder canvas = new Builder(DETAILED_CANVAS_SIZE);
        int size = DETAILED_CANVAS_SIZE;

        canvas.rect(0, 0, size, size, PANEL, LAYER_FIELD);
        drawBackground(canvas, emblem, size);

        for (int index = 0; index < emblem.layers().size(); index++) {
            EmblemLayer layer = emblem.layers().get(index);

            if (layer.symbol() == EmblemSymbol.NONE) {
                continue;
            }

            int centerX = size / 2 + scaleOffset(layer.offsetX(), size);
            int centerY = size / 2 + scaleOffset(layer.offsetY(), size);
            int symbolSize = Math.max(8, (size * 5 / 12) * layer.scale() / 100);
            drawSymbol(
                    canvas,
                    layer.symbol(),
                    layer.color().argb(),
                    centerX,
                    centerY,
                    symbolSize,
                    LAYER_SYMBOL_BASE + index * 2
            );
        }

        return canvas.build();
    }

    public static EmblemRenderPlan marker(OrganizationEmblem emblem) {
        Builder canvas = new Builder(MARKER_CANVAS_SIZE);
        int size = MARKER_CANVAS_SIZE;

        canvas.rect(0, 0, size, size, PANEL, LAYER_FIELD);
        drawBackground(canvas, emblem, size);

        for (int index = 0; index < emblem.layers().size(); index++) {
            EmblemLayer layer = emblem.layers().get(index);

            if (layer.symbol() == EmblemSymbol.NONE) {
                continue;
            }

            int centerX = size / 2 + scaleOffset(layer.offsetX(), size);
            int centerY = size / 2 + scaleOffset(layer.offsetY(), size);
            int symbolSize = Math.max(4, (size * 5 / 12) * layer.scale() / 100);
            drawSymbol(
                    canvas,
                    layer.symbol(),
                    layer.color().argb(),
                    centerX,
                    centerY,
                    symbolSize,
                    LAYER_SYMBOL_BASE + index * 2
            );
        }

        return canvas.build();
    }

    private static void drawBackground(Builder canvas, OrganizationEmblem emblem, int size) {
        if (emblem.border() == EmblemBorder.NONE) {
            int inset = Math.max(1, size / 12);
            boolean[][] field = createShapeMask(emblem.background(), size - inset * 2);
            paintMask(canvas, field, inset, inset, emblem.backgroundColor().argb(), LAYER_BACKGROUND);
            return;
        }

        int outerInset = Math.max(1, size / 16);
        boolean[][] outer = createShapeMask(emblem.background(), size - outerInset * 2);

        if (emblem.border() == EmblemBorder.CLASSIC) {
            int width = Math.max(1, size / 32);
            paintMask(canvas, outer, outerInset, outerInset, emblem.borderColor().argb(), LAYER_BORDER);
            paintMask(
                    canvas,
                    erodeMask(outer, width),
                    outerInset,
                    outerInset,
                    emblem.backgroundColor().argb(),
                    LAYER_BACKGROUND
            );
            return;
        }

        int width = Math.max(1, size / 48);
        boolean[][] gap = erodeMask(outer, width);
        boolean[][] innerBorder = erodeMask(gap, width);
        boolean[][] field = erodeMask(innerBorder, width);

        paintMask(canvas, outer, outerInset, outerInset, emblem.borderColor().argb(), LAYER_BORDER);
        paintMask(canvas, gap, outerInset, outerInset, PANEL, LAYER_BORDER + 1);
        paintMask(canvas, innerBorder, outerInset, outerInset, emblem.borderColor().argb(), LAYER_BORDER + 2);
        paintMask(canvas, field, outerInset, outerInset, emblem.backgroundColor().argb(), LAYER_BACKGROUND);
    }

    private static boolean[][] createShapeMask(EmblemBackground shape, int size) {
        boolean[][] mask = new boolean[size][size];
        int center = size / 2;

        for (int row = 0; row < size; row++) {
            int inset = switch (shape) {
                case SHIELD -> shieldInset(row, size);
                case BANNER -> Math.max(1, size / 20);
                case DIAMOND -> Math.max(0, Math.abs(size - 1 - row * 2) / 2);
                case ROUND -> roundedInset(row, size);
            };

            int left = inset;
            int right = size - inset;

            if (shape == EmblemBackground.BANNER && row >= size * 3 / 4) {
                int notch = Math.max(1, (row - size * 3 / 4 + 1) / 2);
                fillMaskRow(mask, row, left, center - notch);
                fillMaskRow(mask, row, center + notch, right);
            } else {
                fillMaskRow(mask, row, left, right);
            }
        }

        return mask;
    }

    private static void fillMaskRow(boolean[][] mask, int row, int left, int right) {
        for (int column = Math.max(0, left); column < Math.min(mask[row].length, right); column++) {
            mask[row][column] = true;
        }
    }

    private static boolean[][] erodeMask(boolean[][] source, int amount) {
        boolean[][] result = source;

        for (int step = 0; step < amount; step++) {
            boolean[][] next = new boolean[result.length][result.length];

            for (int row = 0; row < result.length; row++) {
                for (int column = 0; column < result[row].length; column++) {
                    next[row][column] = isFilled(result, column, row)
                            && isFilled(result, column - 1, row)
                            && isFilled(result, column + 1, row)
                            && isFilled(result, column, row - 1)
                            && isFilled(result, column, row + 1);
                }
            }

            result = next;
        }

        return result;
    }

    private static boolean isFilled(boolean[][] mask, int column, int row) {
        return row >= 0
                && row < mask.length
                && column >= 0
                && column < mask[row].length
                && mask[row][column];
    }

    private static void paintMask(
            Builder canvas,
            boolean[][] mask,
            int left,
            int top,
            int color,
            int layer
    ) {
        for (int row = 0; row < mask.length; row++) {
            int start = -1;

            for (int column = 0; column <= mask[row].length; column++) {
                boolean filled = column < mask[row].length && mask[row][column];

                if (filled && start < 0) {
                    start = column;
                } else if (!filled && start >= 0) {
                    canvas.rect(left + start, top + row, left + column, top + row + 1, color, layer);
                    start = -1;
                }
            }
        }
    }

    private static int shieldInset(int row, int size) {
        int shoulder = Math.max(1, size / 20);
        int taperStart = size * 7 / 12;

        if (row < taperStart) {
            return shoulder;
        }

        int taperRows = Math.max(1, size - taperStart);
        int taper = (row - taperStart) * (size / 2 - shoulder) / taperRows;
        return Math.min(size / 2 - 1, shoulder + taper);
    }

    private static int roundedInset(int row, int size) {
        double radius = size / 2.0;
        double y = row + 0.5 - radius;
        double width = Math.sqrt(Math.max(0.0, radius * radius - y * y));
        return Math.max(0, (int) Math.floor(radius - width));
    }

    private static EmblemRenderPlan flatten(EmblemRenderPlan plan) {
        int size = plan.canvasSize();
        int[] colours = new int[size * size];
        int[] layers = new int[size * size];
        Arrays.fill(layers, Integer.MIN_VALUE);

        for (EmblemPrimitive primitive : plan.primitives()) {
            for (int y = primitive.top(); y < primitive.bottom(); y++) {
                for (int x = primitive.left(); x < primitive.right(); x++) {
                    int index = y * size + x;
                    if (primitive.layer() >= layers[index]) {
                        layers[index] = primitive.layer();
                        colours[index] = primitive.color();
                    }
                }
            }
        }

        List<EmblemPrimitive> flattened = new ArrayList<>();
        Map<RunKey, RectAccumulator> active = new LinkedHashMap<>();

        for (int y = 0; y < size; y++) {
            Map<RunKey, RectAccumulator> next = new LinkedHashMap<>();
            int x = 0;

            while (x < size) {
                int index = y * size + x;
                int color = colours[index];
                int end = x + 1;

                while (end < size && colours[y * size + end] == color) {
                    end++;
                }

                RunKey key = new RunKey(x, end, color);
                RectAccumulator continuing = active.remove(key);

                if (continuing == null) {
                    continuing = new RectAccumulator(x, y, end, y + 1, color);
                } else {
                    continuing.bottom = y + 1;
                }

                next.put(key, continuing);
                x = end;
            }

            for (RectAccumulator finished : active.values()) {
                flattened.add(finished.toPrimitive());
            }

            active = next;
        }

        for (RectAccumulator finished : active.values()) {
            flattened.add(finished.toPrimitive());
        }

        return new EmblemRenderPlan(size, List.copyOf(flattened));
    }

    private static void drawSymbol(
            Builder canvas,
            EmblemSymbol symbol,
            int color,
            int centerX,
            int centerY,
            int size,
            int layer
    ) {
        int half = Math.max(2, size / 2);
        int stroke = Math.max(1, size / 10);

        switch (symbol) {
            case NONE -> {
            }
            case STAR -> drawGlyph(canvas, STAR_GLYPH, centerX, centerY, size, color, layer);
            case MOUNTAIN -> {
                int peak = Math.max(stroke * 2, half * 3 / 4);
                fillTriangle(canvas, centerX - peak / 3, centerY - peak,
                        peak + peak / 2, peak, color, layer);
                fillTriangle(canvas, centerX + peak / 2, centerY - peak / 2,
                        peak, peak * 2 / 3, color, layer);
                canvas.rect(centerX - half, centerY + peak / 2,
                        centerX + half, centerY + peak / 2 + stroke, color, layer);
            }
            case SWORD -> drawGlyph(canvas, SWORD_GLYPH, centerX, centerY, size, color, layer);
            case FLAME -> drawGlyph(canvas, FLAME_GLYPH, centerX, centerY, size, color, layer);
            case LEAF -> drawGlyph(canvas, LEAF_GLYPH, centerX, centerY, size, color, layer);
            case CROWN -> {
                canvas.rect(centerX - half, centerY + stroke,
                        centerX + half, centerY + half / 2 + stroke, color, layer);
                fillTriangle(canvas, centerX - half * 2 / 3, centerY - half / 2,
                        half / 2 + stroke, half / 3, color, layer);
                fillTriangle(canvas, centerX, centerY - half,
                        half + stroke, half / 3, color, layer);
                fillTriangle(canvas, centerX + half * 2 / 3, centerY - half / 2,
                        half / 2 + stroke, half / 3, color, layer);
                canvas.rect(centerX - half, centerY + half / 2 + stroke,
                        centerX + half, centerY + half / 2 + stroke * 2, color, layer);
            }
            case TRIANGLE -> fillTriangle(canvas, centerX, centerY - half,
                    half * 2, half, color, layer);
            case CIRCLE -> fillEllipse(canvas, centerX, centerY, half, half, color, layer);
            case SQUARE -> canvas.rect(centerX - half, centerY - half,
                    centerX + half, centerY + half, color, layer);
            case SUN -> drawGlyph(canvas, SUN_GLYPH, centerX, centerY, size, color, layer);
            case MOON -> drawMoon(canvas, centerX, centerY, half, stroke, color, layer);
            case LOTUS -> drawGlyph(canvas, LOTUS_GLYPH, centerX, centerY, size, color, layer);
            case WINGS -> drawGlyph(canvas, WINGS_GLYPH, centerX, centerY, size, color, layer);
            case HAMMER -> drawGlyph(canvas, HAMMER_GLYPH, centerX, centerY, size, color, layer);
            case BOOK -> drawGlyph(canvas, BOOK_GLYPH, centerX, centerY, size, color, layer);
            case TOWER -> {
                canvas.rect(centerX - half / 2, centerY - half / 2,
                        centerX + half / 2, centerY + half, color, layer);
                canvas.rect(centerX - half / 2 - stroke, centerY - half / 2 - stroke * 2,
                        centerX + half / 2 + stroke, centerY - half / 2, color, layer);
                canvas.rect(centerX - half / 2, centerY - half / 2 - stroke * 3,
                        centerX - half / 2 + stroke * 2, centerY - half / 2, color, layer);
                canvas.rect(centerX + half / 2 - stroke * 2, centerY - half / 2 - stroke * 3,
                        centerX + half / 2, centerY - half / 2, color, layer);
                canvas.rect(centerX - stroke, centerY + half / 2,
                        centerX + stroke, centerY + half, PANEL, layer + 1);
            }
            case WAVE -> {
                for (int row = 0; row < 3; row++) {
                    int y = centerY - half / 2 + row * stroke * 3;
                    canvas.rect(centerX - half, y,
                            centerX - stroke, y + stroke, color, layer);
                    canvas.rect(centerX - stroke, y - stroke,
                            centerX + half / 2, y, color, layer);
                    canvas.rect(centerX + half / 2, y,
                            centerX + half, y + stroke, color, layer);
                }
            }
        }
    }

    private static void drawGlyph(
            Builder canvas,
            String[] glyph,
            int centerX,
            int centerY,
            int size,
            int color,
            int layer
    ) {
        int drawSize = Math.max(4, size);
        int left = centerX - drawSize / 2;
        int top = centerY - drawSize / 2;
        int sourceWidth = glyph[0].length();
        int sourceHeight = glyph.length;

        for (int row = 0; row < drawSize; row++) {
            String sourceRow = glyph[row * sourceHeight / drawSize];
            int start = -1;

            for (int column = 0; column <= drawSize; column++) {
                boolean filled = column < drawSize
                        && sourceRow.charAt(column * sourceWidth / drawSize) != '.';

                if (filled && start < 0) {
                    start = column;
                } else if (!filled && start >= 0) {
                    canvas.rect(left + start, top + row, left + column, top + row + 1, color, layer);
                    start = -1;
                }
            }
        }
    }

    private static void drawMoon(
            Builder canvas,
            int centerX,
            int centerY,
            int half,
            int stroke,
            int color,
            int layer
    ) {
        for (int row = -half; row <= half; row++) {
            double normalized = row / (double) Math.max(1, half);
            int extent = (int) Math.round(Math.sqrt(Math.max(0.0, 1.0 - normalized * normalized)) * half);
            int inner = Math.max(stroke, extent / 2);
            canvas.rect(centerX - extent, centerY + row,
                    centerX - inner + stroke, centerY + row + 1, color, layer);
        }
    }

    private static void fillTriangle(
            Builder canvas,
            int centerX,
            int top,
            int height,
            int maximumHalfWidth,
            int color,
            int layer
    ) {
        for (int row = 0; row < height; row++) {
            int width = Math.max(1, maximumHalfWidth * (row + 1) / height);
            canvas.rect(centerX - width, top + row,
                    centerX + width, top + row + 1, color, layer);
        }
    }

    private static void fillEllipse(
            Builder canvas,
            int centerX,
            int centerY,
            int radiusX,
            int radiusY,
            int color,
            int layer
    ) {
        for (int row = -radiusY; row <= radiusY; row++) {
            double normalized = row / (double) Math.max(1, radiusY);
            int width = Math.max(1, (int) Math.round(
                    Math.sqrt(Math.max(0.0, 1.0 - normalized * normalized)) * radiusX
            ));
            canvas.rect(centerX - width, centerY + row,
                    centerX + width, centerY + row + 1, color, layer);
        }
    }

    private static int scaleOffset(int value, int size) {
        return Math.round(size * (value / 100.0F));
    }

    private record RunKey(int left, int right, int color) {
    }

    private static final class RectAccumulator {
        private final int left;
        private final int top;
        private final int right;
        private int bottom;
        private final int color;

        private RectAccumulator(int left, int top, int right, int bottom, int color) {
            this.left = left;
            this.top = top;
            this.right = right;
            this.bottom = bottom;
            this.color = color;
        }

        private EmblemPrimitive toPrimitive() {
            return new EmblemPrimitive(left, top, right, bottom, color, 0);
        }
    }

    private static final class Builder {
        private final int size;
        private final List<EmblemPrimitive> primitives = new ArrayList<>();

        private Builder(int size) {
            this.size = size;
        }

        private void rect(int left, int top, int right, int bottom, int color, int layer) {
            int clippedLeft = Math.max(0, left);
            int clippedTop = Math.max(0, top);
            int clippedRight = Math.min(size, right);
            int clippedBottom = Math.min(size, bottom);

            if (clippedRight > clippedLeft && clippedBottom > clippedTop) {
                primitives.add(new EmblemPrimitive(
                        clippedLeft,
                        clippedTop,
                        clippedRight,
                        clippedBottom,
                        color,
                        layer
                ));
            }
        }

        private EmblemRenderPlan build() {
            return new EmblemRenderPlan(size, List.copyOf(primitives));
        }
    }
}
