package net.zic.guildengine.features.emblem;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record EmblemLayer(
        EmblemSymbol symbol,
        EmblemColor color,
        int offsetX,
        int offsetY,
        int scale
) {

    public static final int MIN_OFFSET = -50;
    public static final int MAX_OFFSET = 50;
    public static final int OFFSET_STEP = 1;
    public static final int MIN_SCALE = 25;
    public static final int MAX_SCALE = 125;
    public static final int SCALE_STEP = 5;

    private static final Codec<EmblemSymbol> SYMBOL_CODEC =
            Codec.STRING.xmap(EmblemSymbol::fromId, EmblemSymbol::id);

    private static final Codec<EmblemColor> COLOR_CODEC =
            Codec.STRING.xmap(EmblemColor::fromId, EmblemColor::id);

    public static final Codec<EmblemLayer> CODEC =
            RecordCodecBuilder.create(instance -> instance.group(
                    SYMBOL_CODEC.optionalFieldOf("symbol", EmblemSymbol.NONE)
                            .forGetter(EmblemLayer::symbol),
                    COLOR_CODEC.optionalFieldOf("color", EmblemColor.GOLD)
                            .forGetter(EmblemLayer::color),
                    Codec.INT.optionalFieldOf("offset_x", 0)
                            .forGetter(EmblemLayer::offsetX),
                    Codec.INT.optionalFieldOf("offset_y", 0)
                            .forGetter(EmblemLayer::offsetY),
                    Codec.INT.optionalFieldOf("scale", 100)
                            .forGetter(EmblemLayer::scale)
            ).apply(instance, EmblemLayer::new));

    public EmblemLayer {
        offsetX = clampOffset(offsetX);
        offsetY = clampOffset(offsetY);
        scale = clampScale(scale);
    }

    public static EmblemLayer centered(EmblemSymbol symbol, EmblemColor color, int scale) {
        return new EmblemLayer(symbol, color, 0, 0, scale);
    }

    public EmblemLayer withSymbol(EmblemSymbol value) {
        return new EmblemLayer(value, color, offsetX, offsetY, scale);
    }

    public EmblemLayer withColor(EmblemColor value) {
        return new EmblemLayer(symbol, value, offsetX, offsetY, scale);
    }

    public EmblemLayer withOffsetX(int value) {
        return new EmblemLayer(symbol, color, value, offsetY, scale);
    }

    public EmblemLayer withOffsetY(int value) {
        return new EmblemLayer(symbol, color, offsetX, value, scale);
    }

    public EmblemLayer withScale(int value) {
        return new EmblemLayer(symbol, color, offsetX, offsetY, value);
    }

    public EmblemLayer resetPlacement() {
        return new EmblemLayer(symbol, color, 0, 0, scale);
    }

    private static int clampOffset(int value) {
        return Math.max(MIN_OFFSET, Math.min(MAX_OFFSET, value));
    }

    private static int clampScale(int value) {
        return Math.max(MIN_SCALE, Math.min(MAX_SCALE, value));
    }
}
