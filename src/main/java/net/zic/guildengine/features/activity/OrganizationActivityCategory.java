package net.zic.guildengine.features.activity;

import java.util.Arrays;

public enum OrganizationActivityCategory {

    MEMBERS("members", "gui.guildengine.activity.category.members"),
    ROLES("roles", "gui.guildengine.activity.category.roles"),
    SETTINGS("settings", "gui.guildengine.activity.category.settings"),
    TERRITORY("territory", "gui.guildengine.activity.category.territory"),
    TREASURY("treasury", "gui.guildengine.activity.category.treasury"),
    MISSIONS("missions", "gui.guildengine.activity.category.missions"),
    ALLIANCES("alliances", "gui.guildengine.activity.category.alliances"),
    CHAT("chat", "gui.guildengine.activity.category.chat"),
    SYSTEM("system", "gui.guildengine.activity.category.system");

    private final String id;
    private final String translationKey;

    private OrganizationActivityCategory(String id, String translationKey) {
        this.id = id;
        this.translationKey = translationKey;
    }

    public String id() {
        return id;
    }

    public String translationKey() {
        return translationKey;
    }

    public static OrganizationActivityCategory fromId(String id) {
        return Arrays.stream(values())
                .filter(category -> category.id.equals(id))
                .findFirst()
                .orElse(SYSTEM);
    }
}
