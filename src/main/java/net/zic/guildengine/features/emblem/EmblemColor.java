package net.zic.guildengine.features.emblem;

import java.util.Arrays;

public enum EmblemColor {

    GOLD("gold", "Gold", 0xFFF1C232),
    JADE("jade", "Jade", 0xFF45B293),
    CRIMSON("crimson", "Crimson", 0xFFD9584F),
    AZURE("azure", "Azure", 0xFF4F83C7),
    IVORY("ivory", "Ivory", 0xFFF0E6D2),
    CHARCOAL("charcoal", "Charcoal", 0xFF28241E),
    BRONZE("bronze", "Bronze", 0xFFC18448),
    VIOLET("violet", "Violet", 0xFF9967C6);

    private final String id;
    private final String displayName;
    private final int argb;

    private EmblemColor(String id, String displayName, int argb) {
        this.id = id;
        this.displayName = displayName;
        this.argb = argb;
    }

    public String id() {
        return id;
    }

    public String displayName() {
        return displayName;
    }

    public String translationKey() {
        return "gui.guildengine.emblem.color." + id;
    }

    public int argb() {
        return argb;
    }

    public EmblemColor next() {
        EmblemColor[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public EmblemColor previous() {
        EmblemColor[] values = values();
        return values[(ordinal() + values.length - 1) % values.length];
    }

    public static EmblemColor fromId(String id) {
        return Arrays.stream(values())
                .filter(color -> color.id.equals(id))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown emblem colour: " + id));
    }
}
