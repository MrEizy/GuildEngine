package net.zic.guildengine.client.ui.map;

import java.util.Locale;

public enum TerritoryMapMode {
    TERRAIN("terrain", "gui.guildengine.territory.map.mode.terrain"),
    POLITICAL("political", "gui.guildengine.territory.map.mode.political"),
    INFLUENCE("influence", "gui.guildengine.territory.map.mode.influence"),
    STANDARDS("standards", "gui.guildengine.territory.map.mode.standards"),
    CUSTOM("custom", "gui.guildengine.territory.map.mode.custom");

    private final String id;
    private final String translationKey;

    TerritoryMapMode(String id, String translationKey) {
        this.id = id;
        this.translationKey = translationKey;
    }

    public String id() {
        return id;
    }

    public String translationKey() {
        return translationKey;
    }

    public boolean preset() {
        return this != CUSTOM;
    }

    public static TerritoryMapMode fromId(String id) {
        if (id == null || id.isBlank()) {
            return POLITICAL;
        }

        String normalized = id.strip().toLowerCase(Locale.ROOT);
        for (TerritoryMapMode mode : values()) {
            if (mode.id.equals(normalized)) {
                return mode;
            }
        }
        return POLITICAL;
    }
}
