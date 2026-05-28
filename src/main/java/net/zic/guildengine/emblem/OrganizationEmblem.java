package net.zic.guildengine.emblem;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Optional;


public record OrganizationEmblem(
        EmblemBackground background,
        EmblemColor backgroundColor,
        EmblemSymbol primarySymbol,
        EmblemColor primaryColor,
        EmblemSymbol secondarySymbol,
        EmblemColor secondaryColor,
        EmblemBorder border,
        EmblemColor borderColor,
        int primaryOffsetX,
        int primaryOffsetY,
        int secondaryOffsetX,
        int secondaryOffsetY
) {

    public static final int MIN_SYMBOL_OFFSET = -25;
    public static final int MAX_SYMBOL_OFFSET = 25;
    public static final int SYMBOL_OFFSET_STEP = 1;

    private static final Codec<EmblemBackground> BACKGROUND_CODEC =
            Codec.STRING.xmap(EmblemBackground::fromId, EmblemBackground::id);

    private static final Codec<EmblemColor> COLOR_CODEC =
            Codec.STRING.xmap(EmblemColor::fromId, EmblemColor::id);

    private static final Codec<EmblemSymbol> SYMBOL_CODEC =
            Codec.STRING.xmap(EmblemSymbol::fromId, EmblemSymbol::id);

    private static final Codec<EmblemBorder> BORDER_CODEC =
            Codec.STRING.xmap(EmblemBorder::fromId, EmblemBorder::id);

    public static final Codec<OrganizationEmblem> CODEC =
            RecordCodecBuilder.create(instance -> instance.group(
                    BACKGROUND_CODEC.optionalFieldOf("background", EmblemBackground.SHIELD)
                            .forGetter(OrganizationEmblem::background),
                    COLOR_CODEC.optionalFieldOf("background_color", EmblemColor.JADE)
                            .forGetter(OrganizationEmblem::backgroundColor),
                    SYMBOL_CODEC.optionalFieldOf("primary_symbol", EmblemSymbol.SWORD)
                            .forGetter(OrganizationEmblem::primarySymbol),
                    COLOR_CODEC.optionalFieldOf("primary_color", EmblemColor.GOLD)
                            .forGetter(OrganizationEmblem::primaryColor),
                    SYMBOL_CODEC.optionalFieldOf("secondary_symbol", EmblemSymbol.NONE)
                            .forGetter(OrganizationEmblem::secondarySymbol),
                    COLOR_CODEC.optionalFieldOf("secondary_color", EmblemColor.IVORY)
                            .forGetter(OrganizationEmblem::secondaryColor),
                    BORDER_CODEC.optionalFieldOf("border", EmblemBorder.CLASSIC)
                            .forGetter(OrganizationEmblem::border),
                    COLOR_CODEC.optionalFieldOf("border_color", EmblemColor.GOLD)
                            .forGetter(OrganizationEmblem::borderColor),
                    Codec.INT.optionalFieldOf("primary_offset_x", 0)
                            .forGetter(OrganizationEmblem::primaryOffsetX),
                    Codec.INT.optionalFieldOf("primary_offset_y", 0)
                            .forGetter(OrganizationEmblem::primaryOffsetY),
                    Codec.INT.optionalFieldOf("secondary_offset_x", 0)
                            .forGetter(OrganizationEmblem::secondaryOffsetX),
                    Codec.INT.optionalFieldOf("secondary_offset_y", 0)
                            .forGetter(OrganizationEmblem::secondaryOffsetY)
            ).apply(instance, OrganizationEmblem::new));

    public OrganizationEmblem {
        primaryOffsetX = clampOffset(primaryOffsetX);
        primaryOffsetY = clampOffset(primaryOffsetY);
        secondaryOffsetX = clampOffset(secondaryOffsetX);
        secondaryOffsetY = clampOffset(secondaryOffsetY);
    }

    public static OrganizationEmblem defaultEmblem() {
        return new OrganizationEmblem(
                EmblemBackground.SHIELD,
                EmblemColor.JADE,
                EmblemSymbol.SWORD,
                EmblemColor.GOLD,
                EmblemSymbol.NONE,
                EmblemColor.IVORY,
                EmblemBorder.CLASSIC,
                EmblemColor.GOLD,
                0,
                0,
                0,
                0
        );
    }

    public String toWire() {
        return String.join(";",
                background.id(),
                backgroundColor.id(),
                primarySymbol.id(),
                primaryColor.id(),
                secondarySymbol.id(),
                secondaryColor.id(),
                border.id(),
                borderColor.id(),
                Integer.toString(primaryOffsetX),
                Integer.toString(primaryOffsetY),
                Integer.toString(secondaryOffsetX),
                Integer.toString(secondaryOffsetY)
        );
    }

    public static Optional<OrganizationEmblem> fromWire(String value) {
        if (value == null) {
            return Optional.empty();
        }

        String[] parts = value.split(";", -1);

        if (parts.length != 8 && parts.length != 12) {
            return Optional.empty();
        }

        try {
            int primaryX = parts.length == 12 ? Integer.parseInt(parts[8]) : 0;
            int primaryY = parts.length == 12 ? Integer.parseInt(parts[9]) : 0;
            int secondaryX = parts.length == 12 ? Integer.parseInt(parts[10]) : 0;
            int secondaryY = parts.length == 12 ? Integer.parseInt(parts[11]) : 0;

            return Optional.of(new OrganizationEmblem(
                    EmblemBackground.fromId(parts[0]),
                    EmblemColor.fromId(parts[1]),
                    EmblemSymbol.fromId(parts[2]),
                    EmblemColor.fromId(parts[3]),
                    EmblemSymbol.fromId(parts[4]),
                    EmblemColor.fromId(parts[5]),
                    EmblemBorder.fromId(parts[6]),
                    EmblemColor.fromId(parts[7]),
                    primaryX,
                    primaryY,
                    secondaryX,
                    secondaryY
            ));
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }

    public OrganizationEmblem withBackground(EmblemBackground value) {
        return copy(value, backgroundColor, primarySymbol, primaryColor, secondarySymbol, secondaryColor,
                border, borderColor, primaryOffsetX, primaryOffsetY, secondaryOffsetX, secondaryOffsetY);
    }

    public OrganizationEmblem withBackgroundColor(EmblemColor value) {
        return copy(background, value, primarySymbol, primaryColor, secondarySymbol, secondaryColor,
                border, borderColor, primaryOffsetX, primaryOffsetY, secondaryOffsetX, secondaryOffsetY);
    }

    public OrganizationEmblem withPrimarySymbol(EmblemSymbol value) {
        return copy(background, backgroundColor, value, primaryColor, secondarySymbol, secondaryColor,
                border, borderColor, primaryOffsetX, primaryOffsetY, secondaryOffsetX, secondaryOffsetY);
    }

    public OrganizationEmblem withPrimaryColor(EmblemColor value) {
        return copy(background, backgroundColor, primarySymbol, value, secondarySymbol, secondaryColor,
                border, borderColor, primaryOffsetX, primaryOffsetY, secondaryOffsetX, secondaryOffsetY);
    }

    public OrganizationEmblem withSecondarySymbol(EmblemSymbol value) {
        return copy(background, backgroundColor, primarySymbol, primaryColor, value, secondaryColor,
                border, borderColor, primaryOffsetX, primaryOffsetY, secondaryOffsetX, secondaryOffsetY);
    }

    public OrganizationEmblem withSecondaryColor(EmblemColor value) {
        return copy(background, backgroundColor, primarySymbol, primaryColor, secondarySymbol, value,
                border, borderColor, primaryOffsetX, primaryOffsetY, secondaryOffsetX, secondaryOffsetY);
    }

    public OrganizationEmblem withBorder(EmblemBorder value) {
        return copy(background, backgroundColor, primarySymbol, primaryColor, secondarySymbol, secondaryColor,
                value, borderColor, primaryOffsetX, primaryOffsetY, secondaryOffsetX, secondaryOffsetY);
    }

    public OrganizationEmblem withBorderColor(EmblemColor value) {
        return copy(background, backgroundColor, primarySymbol, primaryColor, secondarySymbol, secondaryColor,
                border, value, primaryOffsetX, primaryOffsetY, secondaryOffsetX, secondaryOffsetY);
    }

    public OrganizationEmblem withPrimaryOffsetX(int value) {
        return copy(background, backgroundColor, primarySymbol, primaryColor, secondarySymbol, secondaryColor,
                border, borderColor, value, primaryOffsetY, secondaryOffsetX, secondaryOffsetY);
    }

    public OrganizationEmblem withPrimaryOffsetY(int value) {
        return copy(background, backgroundColor, primarySymbol, primaryColor, secondarySymbol, secondaryColor,
                border, borderColor, primaryOffsetX, value, secondaryOffsetX, secondaryOffsetY);
    }

    public OrganizationEmblem withSecondaryOffsetX(int value) {
        return copy(background, backgroundColor, primarySymbol, primaryColor, secondarySymbol, secondaryColor,
                border, borderColor, primaryOffsetX, primaryOffsetY, value, secondaryOffsetY);
    }

    public OrganizationEmblem withSecondaryOffsetY(int value) {
        return copy(background, backgroundColor, primarySymbol, primaryColor, secondarySymbol, secondaryColor,
                border, borderColor, primaryOffsetX, primaryOffsetY, secondaryOffsetX, value);
    }

    public OrganizationEmblem resetOffsets() {
        return copy(background, backgroundColor, primarySymbol, primaryColor, secondarySymbol, secondaryColor,
                border, borderColor, 0, 0, 0, 0);
    }

    private static int clampOffset(int value) {
        return Math.max(MIN_SYMBOL_OFFSET, Math.min(MAX_SYMBOL_OFFSET, value));
    }

    private static OrganizationEmblem copy(
            EmblemBackground background,
            EmblemColor backgroundColor,
            EmblemSymbol primarySymbol,
            EmblemColor primaryColor,
            EmblemSymbol secondarySymbol,
            EmblemColor secondaryColor,
            EmblemBorder border,
            EmblemColor borderColor,
            int primaryOffsetX,
            int primaryOffsetY,
            int secondaryOffsetX,
            int secondaryOffsetY
    ) {
        return new OrganizationEmblem(background, backgroundColor, primarySymbol, primaryColor,
                secondarySymbol, secondaryColor, border, borderColor,
                primaryOffsetX, primaryOffsetY, secondaryOffsetX, secondaryOffsetY);
    }
}
