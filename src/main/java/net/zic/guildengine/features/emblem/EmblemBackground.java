package net.zic.guildengine.features.emblem;

import java.util.Arrays;

public enum EmblemBackground {

    SHIELD("shield", "Shield"),
    BANNER("banner", "Banner"),
    DIAMOND("diamond", "Diamond"),
    ROUND("round", "Round");

    private final String id;
    private final String displayName;

    private EmblemBackground(String id, String displayName) {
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
        return "gui.guildengine.emblem.background." + id;
    }

    public EmblemBackground next() {
        EmblemBackground[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public EmblemBackground previous() {
        EmblemBackground[] values = values();
        return values[(ordinal() + values.length - 1) % values.length];
    }

    public static EmblemBackground fromId(String id) {
        return Arrays.stream(values())
                .filter(background -> background.id.equals(id))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown emblem background: " + id));
    }
}
