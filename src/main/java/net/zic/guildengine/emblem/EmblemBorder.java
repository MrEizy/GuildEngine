package net.zic.guildengine.emblem;

import java.util.Arrays;

public enum EmblemBorder {

    NONE("none", "None"),
    CLASSIC("classic", "Classic"),
    DOUBLE("double", "Double"),
    RUNED("runed", "Runed");

    private final String id;
    private final String displayName;

    private EmblemBorder(String id, String displayName) {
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
        return "gui.guildengine.emblem.border." + id;
    }

    public EmblemBorder next() {
        EmblemBorder[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public EmblemBorder previous() {
        EmblemBorder[] values = values();
        return values[(ordinal() + values.length - 1) % values.length];
    }

    public static EmblemBorder fromId(String id) {
        return Arrays.stream(values())
                .filter(border -> border.id.equals(id))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown emblem border: " + id));
    }
}
