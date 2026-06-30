package net.zic.guildengine.features.emblem;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.StringJoiner;

public record OrganizationEmblem(
        EmblemBackground background,
        EmblemColor backgroundColor,
        List<EmblemLayer> layers,
        EmblemBorder border,
        EmblemColor borderColor
) {

    public static final int MAX_LAYERS = 5;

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
                    EmblemLayer.CODEC.listOf().optionalFieldOf("layers", List.of())
                            .forGetter(OrganizationEmblem::layers),
                    BORDER_CODEC.optionalFieldOf("border", EmblemBorder.CLASSIC)
                            .forGetter(OrganizationEmblem::border),
                    COLOR_CODEC.optionalFieldOf("border_color", EmblemColor.GOLD)
                            .forGetter(OrganizationEmblem::borderColor),
                    SYMBOL_CODEC.optionalFieldOf("primary_symbol", EmblemSymbol.SWORD)
                            .forGetter(emblem -> emblem.compatibilityLayer(0, defaultPrimary()).symbol()),
                    COLOR_CODEC.optionalFieldOf("primary_color", EmblemColor.GOLD)
                            .forGetter(emblem -> emblem.compatibilityLayer(0, defaultPrimary()).color()),
                    SYMBOL_CODEC.optionalFieldOf("secondary_symbol", EmblemSymbol.NONE)
                            .forGetter(emblem -> emblem.compatibilityLayer(1, defaultSecondary()).symbol()),
                    COLOR_CODEC.optionalFieldOf("secondary_color", EmblemColor.IVORY)
                            .forGetter(emblem -> emblem.compatibilityLayer(1, defaultSecondary()).color()),
                    Codec.INT.optionalFieldOf("primary_offset_x", 0)
                            .forGetter(emblem -> emblem.compatibilityLayer(0, defaultPrimary()).offsetX()),
                    Codec.INT.optionalFieldOf("primary_offset_y", 0)
                            .forGetter(emblem -> emblem.compatibilityLayer(0, defaultPrimary()).offsetY()),
                    Codec.INT.optionalFieldOf("secondary_offset_x", 0)
                            .forGetter(emblem -> compatibilitySecondaryOffset(emblem, true)),
                    Codec.INT.optionalFieldOf("secondary_offset_y", 0)
                            .forGetter(emblem -> compatibilitySecondaryOffset(emblem, false))
            ).apply(instance, OrganizationEmblem::fromStored));

    public OrganizationEmblem {
        List<EmblemLayer> accepted = new ArrayList<>();

        if (layers != null) {
            for (EmblemLayer layer : layers) {
                if (layer != null && accepted.size() < MAX_LAYERS) {
                    accepted.add(layer);
                }
            }
        }

        if (accepted.isEmpty()) {
            accepted.add(EmblemLayer.centered(EmblemSymbol.NONE, EmblemColor.GOLD, 100));
        }

        layers = List.copyOf(accepted);
    }

    public static OrganizationEmblem defaultEmblem() {
        return new OrganizationEmblem(
                EmblemBackground.SHIELD,
                EmblemColor.JADE,
                List.of(EmblemLayer.centered(EmblemSymbol.SWORD, EmblemColor.GOLD, 100)),
                EmblemBorder.CLASSIC,
                EmblemColor.GOLD
        );
    }

    public EmblemLayer layer(int index) {
        return layers.get(Math.max(0, Math.min(layers.size() - 1, index)));
    }

    public String toWire() {
        StringJoiner encoded = new StringJoiner(";");
        encoded.add("v2");
        encoded.add(background.id());
        encoded.add(backgroundColor.id());
        encoded.add(border.id());
        encoded.add(borderColor.id());
        encoded.add(Integer.toString(layers.size()));

        for (EmblemLayer layer : layers) {
            encoded.add(layer.symbol().id());
            encoded.add(layer.color().id());
            encoded.add(Integer.toString(layer.offsetX()));
            encoded.add(Integer.toString(layer.offsetY()));
            encoded.add(Integer.toString(layer.scale()));
        }

        return encoded.toString();
    }

    public static Optional<OrganizationEmblem> fromWire(String value) {
        if (value == null) {
            return Optional.empty();
        }

        String[] parts = value.split(";", -1);

        try {
            if (parts.length > 0 && "v2".equals(parts[0])) {
                return fromLayeredWire(parts);
            }

            return fromLegacyWire(parts);
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }

    public OrganizationEmblem withBackground(EmblemBackground value) {
        return new OrganizationEmblem(value, backgroundColor, layers, border, borderColor);
    }

    public OrganizationEmblem withBackgroundColor(EmblemColor value) {
        return new OrganizationEmblem(background, value, layers, border, borderColor);
    }

    public OrganizationEmblem withBorder(EmblemBorder value) {
        return new OrganizationEmblem(background, backgroundColor, layers, value, borderColor);
    }

    public OrganizationEmblem withBorderColor(EmblemColor value) {
        return new OrganizationEmblem(background, backgroundColor, layers, border, value);
    }

    public OrganizationEmblem withLayerSymbol(int index, EmblemSymbol value) {
        return replaceLayer(index, layer(index).withSymbol(value));
    }

    public OrganizationEmblem withLayerColor(int index, EmblemColor value) {
        return replaceLayer(index, layer(index).withColor(value));
    }

    public OrganizationEmblem withLayerOffsetX(int index, int value) {
        return replaceLayer(index, layer(index).withOffsetX(value));
    }

    public OrganizationEmblem withLayerOffsetY(int index, int value) {
        return replaceLayer(index, layer(index).withOffsetY(value));
    }

    public OrganizationEmblem withLayerScale(int index, int value) {
        return replaceLayer(index, layer(index).withScale(value));
    }

    public OrganizationEmblem addLayer() {
        if (layers.size() >= MAX_LAYERS) {
            return this;
        }

        List<EmblemLayer> updated = new ArrayList<>(layers);
        updated.add(EmblemLayer.centered(EmblemSymbol.NONE, EmblemColor.IVORY, 70));
        return new OrganizationEmblem(background, backgroundColor, updated, border, borderColor);
    }

    public OrganizationEmblem removeLayer(int index) {
        if (layers.size() <= 1) {
            return replaceLayer(0, EmblemLayer.centered(EmblemSymbol.NONE, layer(0).color(), 100));
        }

        List<EmblemLayer> updated = new ArrayList<>(layers);
        updated.remove(Math.max(0, Math.min(updated.size() - 1, index)));
        return new OrganizationEmblem(background, backgroundColor, updated, border, borderColor);
    }

    public OrganizationEmblem raiseLayer(int index) {
        return swapLayers(index, index + 1);
    }

    public OrganizationEmblem lowerLayer(int index) {
        return swapLayers(index, index - 1);
    }

    public OrganizationEmblem resetLayerPlacement(int index) {
        return replaceLayer(index, layer(index).resetPlacement());
    }

    private OrganizationEmblem replaceLayer(int index, EmblemLayer value) {
        int acceptedIndex = Math.max(0, Math.min(layers.size() - 1, index));
        List<EmblemLayer> updated = new ArrayList<>(layers);
        updated.set(acceptedIndex, value);
        return new OrganizationEmblem(background, backgroundColor, updated, border, borderColor);
    }

    private OrganizationEmblem swapLayers(int first, int second) {
        if (first < 0 || second < 0 || first >= layers.size() || second >= layers.size()) {
            return this;
        }

        List<EmblemLayer> updated = new ArrayList<>(layers);
        EmblemLayer moving = updated.get(first);
        updated.set(first, updated.get(second));
        updated.set(second, moving);
        return new OrganizationEmblem(background, backgroundColor, updated, border, borderColor);
    }

    private EmblemLayer compatibilityLayer(int index, EmblemLayer fallback) {
        return index < layers.size() ? layers.get(index) : fallback;
    }

    private static int compatibilitySecondaryOffset(OrganizationEmblem emblem, boolean horizontal) {
        if (emblem.layers.size() < 2) {
            return 0;
        }

        int value = horizontal ? emblem.layers.get(1).offsetX() : emblem.layers.get(1).offsetY();
        return Math.max(-25, Math.min(25, value - 22));
    }

    private static Optional<OrganizationEmblem> fromLayeredWire(String[] parts) {
        if (parts.length < 6) {
            return Optional.empty();
        }

        int count = Integer.parseInt(parts[5]);

        if (count < 0 || count > MAX_LAYERS || parts.length != 6 + count * 5) {
            return Optional.empty();
        }

        List<EmblemLayer> layers = new ArrayList<>();

        for (int index = 0; index < count; index++) {
            int start = 6 + index * 5;
            layers.add(new EmblemLayer(
                    EmblemSymbol.fromId(parts[start]),
                    EmblemColor.fromId(parts[start + 1]),
                    Integer.parseInt(parts[start + 2]),
                    Integer.parseInt(parts[start + 3]),
                    Integer.parseInt(parts[start + 4])
            ));
        }

        return Optional.of(new OrganizationEmblem(
                EmblemBackground.fromId(parts[1]),
                EmblemColor.fromId(parts[2]),
                layers,
                EmblemBorder.fromId(parts[3]),
                EmblemColor.fromId(parts[4])
        ));
    }

    private static Optional<OrganizationEmblem> fromLegacyWire(String[] parts) {
        if (parts.length != 8 && parts.length != 12) {
            return Optional.empty();
        }

        int primaryX = parts.length == 12 ? Integer.parseInt(parts[8]) : 0;
        int primaryY = parts.length == 12 ? Integer.parseInt(parts[9]) : 0;
        int secondaryX = parts.length == 12 ? Integer.parseInt(parts[10]) : 0;
        int secondaryY = parts.length == 12 ? Integer.parseInt(parts[11]) : 0;

        return Optional.of(fromStored(
                EmblemBackground.fromId(parts[0]),
                EmblemColor.fromId(parts[1]),
                List.of(),
                EmblemBorder.fromId(parts[6]),
                EmblemColor.fromId(parts[7]),
                EmblemSymbol.fromId(parts[2]),
                EmblemColor.fromId(parts[3]),
                EmblemSymbol.fromId(parts[4]),
                EmblemColor.fromId(parts[5]),
                primaryX,
                primaryY,
                secondaryX,
                secondaryY
        ));
    }

    private static OrganizationEmblem fromStored(
            EmblemBackground background,
            EmblemColor backgroundColor,
            List<EmblemLayer> layers,
            EmblemBorder border,
            EmblemColor borderColor,
            EmblemSymbol primarySymbol,
            EmblemColor primaryColor,
            EmblemSymbol secondarySymbol,
            EmblemColor secondaryColor,
            int primaryOffsetX,
            int primaryOffsetY,
            int secondaryOffsetX,
            int secondaryOffsetY
    ) {
        if (layers != null && !layers.isEmpty()) {
            return new OrganizationEmblem(background, backgroundColor, layers, border, borderColor);
        }

        List<EmblemLayer> migrated = new ArrayList<>();
        migrated.add(new EmblemLayer(primarySymbol, primaryColor, primaryOffsetX, primaryOffsetY, 100));

        if (secondarySymbol != EmblemSymbol.NONE) {
            migrated.add(new EmblemLayer(
                    secondarySymbol,
                    secondaryColor,
                    secondaryOffsetX + 22,
                    secondaryOffsetY + 22,
                    50
            ));
        }

        return new OrganizationEmblem(background, backgroundColor, migrated, border, borderColor);
    }

    private static EmblemLayer defaultPrimary() {
        return EmblemLayer.centered(EmblemSymbol.SWORD, EmblemColor.GOLD, 100);
    }

    private static EmblemLayer defaultSecondary() {
        return EmblemLayer.centered(EmblemSymbol.NONE, EmblemColor.IVORY, 50);
    }
}
