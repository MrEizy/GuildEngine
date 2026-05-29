package net.zic.guildengine.emblem;

import java.util.Arrays;

public enum EmblemSymbol {

    NONE("none", "None"),
    STAR("star", "Star"),
    MOUNTAIN("mountain", "Mountain"),
    SWORD("sword", "Sword"),
    FLAME("flame", "Flame"),
    LEAF("leaf", "Leaf"),
    CROWN("crown", "Crown"),
    TRIANGLE("triangle", "Triangle"),
    CIRCLE("circle", "Circle"),
    SQUARE("square", "Square");

    private final String id;
    private final String displayName;

    private EmblemSymbol(String id, String displayName) {
        this.id = id;
        this.displayName = displayName;
    }

    public String id() {
        return id;
    }

    public String displayName() {
        return displayName;
    }

    public String translationKey() {
        return "gui.guildengine.emblem.symbol." + id;
    }

    public EmblemSymbol next() {
        EmblemSymbol[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public EmblemSymbol previous() {
        EmblemSymbol[] values = values();
        return values[(ordinal() + values.length - 1) % values.length];
    }

    public static EmblemSymbol fromId(String id) {
        return Arrays.stream(values())
                .filter(symbol -> symbol.id.equals(id))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown emblem symbol: " + id));
    }
}
