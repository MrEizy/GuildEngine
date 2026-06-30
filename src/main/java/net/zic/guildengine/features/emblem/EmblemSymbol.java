package net.zic.guildengine.features.emblem;

import java.util.Arrays;

public enum EmblemSymbol {

    NONE("none"),
    STAR("star"),
    MOUNTAIN("mountain"),
    SWORD("sword"),
    FLAME("flame"),
    LEAF("leaf"),
    CROWN("crown"),
    TRIANGLE("triangle"),
    CIRCLE("circle"),
    SQUARE("square"),
    SUN("sun"),
    MOON("moon"),
    LOTUS("lotus"),
    WINGS("wings"),
    HAMMER("hammer"),
    BOOK("book"),
    TOWER("tower"),
    WAVE("wave");

    private final String id;

    EmblemSymbol(String id) {
        this.id = id;
    }

    public String id() {
        return id;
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
