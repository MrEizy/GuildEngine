package net.zic.guildengine.features.emblem;

import java.util.Arrays;

public enum EmblemBorder {

    NONE("none"),
    CLASSIC("classic"),
    DOUBLE("double");

    private final String id;

    EmblemBorder(String id) {
        this.id = id;
    }

    public String id() {
        return id;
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
        if ("runed".equals(id)) {
            return CLASSIC;
        }

        return Arrays.stream(values())
                .filter(border -> border.id.equals(id))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown emblem border: " + id));
    }
}
