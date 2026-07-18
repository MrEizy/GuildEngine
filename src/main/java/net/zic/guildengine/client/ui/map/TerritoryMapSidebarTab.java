package net.zic.guildengine.client.ui.map;

public enum TerritoryMapSidebarTab {
    NONE(""),
    OVERVIEW("gui.guildengine.territory.map.sidebar.overview"),
    LAYERS("gui.guildengine.territory.map.sidebar.layers"),
    STANDARDS("gui.guildengine.territory.map.sidebar.standards");

    private final String translationKey;

    TerritoryMapSidebarTab(String translationKey) {
        this.translationKey = translationKey;
    }

    public String translationKey() {
        return translationKey;
    }
}
