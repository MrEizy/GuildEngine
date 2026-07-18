package net.zic.guildengine.api.territory.map;

import java.util.Locale;

public enum TerritoryMapIcon {
    POINT,
    SECT,
    SETTLEMENT,
    DUNGEON,
    QUEST,
    RESOURCE,
    EVENT;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static TerritoryMapIcon fromId(String id) {
        if (id == null || id.isBlank()) {
            return POINT;
        }

        try {
            return valueOf(id.strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return POINT;
        }
    }
}
