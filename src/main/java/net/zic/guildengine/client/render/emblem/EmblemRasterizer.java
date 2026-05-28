package net.zic.guildengine.client.render.emblem;

import net.zic.guildengine.emblem.EmblemBackground;
import net.zic.guildengine.emblem.EmblemBorder;
import net.zic.guildengine.emblem.EmblemSymbol;
import net.zic.guildengine.emblem.OrganizationEmblem;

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
    private static final int LAYER_BACKGROUND = 2;
    private static final int LAYER_PRIMARY = 3;
    private static final int LAYER_SECONDARY = 4;
    private static final int LAYER_DETAILS = 5;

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

        if (emblem.border() == EmblemBorder.NONE) {
            drawShape(canvas, emblem.background(), emblem.backgroundColor().argb(), 8, 8, size - 16, LAYER_BACKGROUND);
        } else {
            drawBorder(canvas, emblem, 4, 4, size - 8);
            drawShape(canvas, emblem.background(), emblem.backgroundColor().argb(), 12, 12, size - 24, LAYER_BACKGROUND);
        }

        int primaryX = size / 2 + scaleOffset(emblem.primaryOffsetX(), size);
        int primaryY = size / 2 + scaleOffset(emblem.primaryOffsetY(), size);
        int secondaryX = Math.round(size * 0.72F) + scaleOffset(emblem.secondaryOffsetX(), size);
        int secondaryY = Math.round(size * 0.72F) + scaleOffset(emblem.secondaryOffsetY(), size);

        drawSymbol(canvas, emblem.primarySymbol(), emblem.primaryColor().argb(), primaryX, primaryY, size / 2, LAYER_PRIMARY);

        if (emblem.secondarySymbol() != EmblemSymbol.NONE) {
            drawSymbol(canvas, emblem.secondarySymbol(), emblem.secondaryColor().argb(), secondaryX, secondaryY, size / 4, LAYER_SECONDARY);
        }

        if (emblem.border() == EmblemBorder.RUNED) {
            int color = emblem.borderColor().argb();
            rune(canvas, 9, 9, color);
            rune(canvas, size - 15, 9, color);
            rune(canvas, 9, size - 15, color);
            rune(canvas, size - 15, size - 15, color);
        }

        return canvas.build();
    }


    public static EmblemRenderPlan marker(OrganizationEmblem emblem) {
        Builder canvas = new Builder(MARKER_CANVAS_SIZE);
        int size = MARKER_CANVAS_SIZE;

        int border = emblem.border() == EmblemBorder.NONE
                ? emblem.backgroundColor().argb()
                : emblem.borderColor().argb();

        canvas.rect(0, 0, size, size, border, LAYER_BORDER);
        drawShape(canvas, emblem.background(), emblem.backgroundColor().argb(), 2, 2, size - 4, LAYER_BACKGROUND);
        drawMarkerSymbol(canvas, emblem.primarySymbol(), emblem.primaryColor().argb());

        return canvas.build();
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

    private static void drawBorder(
            Builder canvas,
            OrganizationEmblem emblem,
            int left,
            int top,
            int size
    ) {
        int color = emblem.borderColor().argb();
        drawShape(canvas, emblem.background(), color, left, top, size, LAYER_BORDER);

        if (emblem.border() == EmblemBorder.DOUBLE) {
            drawShape(canvas, emblem.background(), PANEL, left + 4, top + 4, size - 8, LAYER_BORDER);
            drawShape(canvas, emblem.background(), color, left + 8, top + 8, size - 16, LAYER_BORDER);
        }
    }

    private static void drawShape(
            Builder canvas,
            EmblemBackground shape,
            int color,
            int left,
            int top,
            int size,
            int layer
    ) {
        int right = left + size;
        int bottom = top + size;
        int unit = Math.max(2, size / 12);

        switch (shape) {
            case SHIELD -> {
                canvas.rect(left + unit, top, right - unit, bottom - unit * 3, color, layer);
                canvas.rect(left + unit * 2, bottom - unit * 3, right - unit * 2, bottom - unit * 2, color, layer);
                canvas.rect(left + unit * 3, bottom - unit * 2, right - unit * 3, bottom - unit, color, layer);
                canvas.rect(left + size / 2 - unit, bottom - unit, left + size / 2 + unit, bottom, color, layer);
            }
            case BANNER -> {
                canvas.rect(left + unit, top, right - unit, bottom - unit * 2, color, layer);
                canvas.rect(left + unit, bottom - unit * 2, left + size / 2 - 1, bottom, color, layer);
                canvas.rect(left + size / 2 + 1, bottom - unit * 2, right - unit, bottom, color, layer);
            }
            case DIAMOND -> {
                int center = left + size / 2;
                int quarter = Math.max(2, size / 4);
                canvas.rect(center - quarter, top, center + quarter, bottom, color, layer);
                canvas.rect(left, top + quarter, right, bottom - quarter, color, layer);
                canvas.rect(center - quarter - unit, top + quarter / 2,
                        center + quarter + unit, bottom - quarter / 2, color, layer);
            }
            case ROUND -> {
                int edge = Math.max(2, size / 6);
                canvas.rect(left + edge, top, right - edge, bottom, color, layer);
                canvas.rect(left, top + edge, right, bottom - edge, color, layer);
                canvas.rect(left + edge / 2, top + edge / 2,
                        right - edge / 2, bottom - edge / 2, color, layer);
            }
        }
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
        int half = Math.max(3, size / 2);
        int stroke = Math.max(2, size / 10);

        switch (symbol) {
            case NONE -> {
            }
            case STAR -> {
                canvas.rect(centerX - stroke, centerY - half, centerX + stroke, centerY + half, color, layer);
                canvas.rect(centerX - half, centerY - stroke, centerX + half, centerY + stroke, color, layer);
                canvas.rect(centerX - half / 2, centerY - half / 2,
                        centerX + half / 2, centerY + half / 2, color, layer);
            }
            case MOUNTAIN -> {
                for (int row = 0; row <= half; row += stroke) {
                    int spread = Math.max(stroke, row);
                    canvas.rect(centerX - spread, centerY - half / 2 + row,
                            centerX + spread, centerY - half / 2 + row + stroke, color, layer);
                }
                canvas.rect(centerX - stroke, centerY - half / 2,
                        centerX + stroke, centerY - half / 2 + stroke * 2, PANEL, layer + 1);
            }
            case SWORD -> {
                canvas.rect(centerX - stroke, centerY - half, centerX + stroke, centerY + half / 2, color, layer);
                canvas.rect(centerX - stroke * 2, centerY - half, centerX + stroke * 2, centerY - half + stroke * 2, color, layer);
                canvas.rect(centerX - half / 2, centerY + half / 3,
                        centerX + half / 2, centerY + half / 3 + stroke * 2, color, layer);
                canvas.rect(centerX - Math.max(1, stroke / 2), centerY + half / 2,
                        centerX + Math.max(1, stroke / 2), centerY + half, color, layer);
            }
            case FLAME -> {
                canvas.rect(centerX - stroke * 2, centerY, centerX + stroke * 2, centerY + half / 2, color, layer);
                canvas.rect(centerX - stroke, centerY - half / 2, centerX + stroke * 2, centerY + half / 3, color, layer);
                canvas.rect(centerX, centerY - half, centerX + stroke * 2, centerY - half / 4, color, layer);
                canvas.rect(centerX - stroke * 3, centerY + half / 3,
                        centerX + stroke * 3, centerY + half / 2 + stroke, color, layer);
            }
            case LEAF -> {
                canvas.rect(centerX - half / 2, centerY - half / 2,
                        centerX + half / 3, centerY + half / 3, color, layer);
                canvas.rect(centerX - half / 3, centerY - half / 2 - stroke,
                        centerX + half / 2, centerY, color, layer);
                canvas.rect(centerX - Math.max(1, stroke / 2), centerY,
                        centerX + Math.max(1, stroke / 2), centerY + half, color, layer);
            }
            case CROWN -> {
                canvas.rect(centerX - half, centerY, centerX + half, centerY + half / 3, color, layer);
                canvas.rect(centerX - half, centerY - half / 2,
                        centerX - half + stroke * 2, centerY, color, layer);
                canvas.rect(centerX - stroke, centerY - half,
                        centerX + stroke, centerY, color, layer);
                canvas.rect(centerX + half - stroke * 2, centerY - half / 2,
                        centerX + half, centerY, color, layer);
                canvas.rect(centerX - half, centerY + half / 3,
                        centerX + half, centerY + half / 3 + stroke, color, layer);
            }
            case TRIANGLE -> {
                for (int row = 0; row <= half; row += stroke) {
                    int spread = Math.max(stroke, row);
                    canvas.rect(centerX - spread, centerY - half + row * 2,
                            centerX + spread, centerY - half + row * 2 + stroke * 2, color, layer);
                }
            }
            case CIRCLE -> {
                int edge = Math.max(stroke, half / 3);
                canvas.rect(centerX - half + edge, centerY - half,
                        centerX + half - edge, centerY + half, color, layer);
                canvas.rect(centerX - half, centerY - half + edge,
                        centerX + half, centerY + half - edge, color, layer);
            }
            case SQUARE -> canvas.rect(
                    centerX - half,
                    centerY - half,
                    centerX + half,
                    centerY + half,
                    color,
                    layer
            );
        }
    }

    private static void drawMarkerSymbol(Builder canvas, EmblemSymbol symbol, int color) {
        switch (symbol) {
            case NONE -> {
            }
            case SQUARE -> canvas.rect(6, 6, 10, 10, color, LAYER_PRIMARY);
            case TRIANGLE, MOUNTAIN -> {
                canvas.rect(7, 5, 9, 7, color, LAYER_PRIMARY);
                canvas.rect(6, 7, 10, 9, color, LAYER_PRIMARY);
                canvas.rect(5, 9, 11, 11, color, LAYER_PRIMARY);
            }
            case CIRCLE -> {
                canvas.rect(6, 5, 10, 11, color, LAYER_PRIMARY);
                canvas.rect(5, 6, 11, 10, color, LAYER_PRIMARY);
            }
            default -> {
                canvas.rect(7, 4, 9, 12, color, LAYER_PRIMARY);
                canvas.rect(4, 7, 12, 9, color, LAYER_PRIMARY);
            }
        }
    }

    private static void rune(Builder canvas, int x, int y, int color) {
        canvas.rect(x, y, x + 4, y + 4, color, LAYER_DETAILS);
        canvas.rect(x + 4, y + 4, x + 6, y + 6, color, LAYER_DETAILS);
    }

    private static int scaleOffset(int value, int size) {
        return Math.round(size * (value / 100.0F));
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
