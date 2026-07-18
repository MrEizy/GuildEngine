package net.zic.guildengine.client.ui.map;

public enum TerritoryMapLayerType {
    TERRAIN("terrain"),
    CLAIMS("claims"),
    BORDERS("borders"),
    INFLUENCE("influence"),
    STANDARDS("standards"),
    CONTESTED("contested"),
    WAYPOINTS("waypoints"),
    POIS("pois"),
    GRID("grid"),
    FOG("fog");

    private final String id;

    TerritoryMapLayerType(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public String translationKey() {
        return "gui.guildengine.territory.map.layer." + id;
    }
}
