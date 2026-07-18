package net.zic.guildengine.client.ui.map.tile;

public record TerritoryMapTileSelection(
        TerritoryMapTileCell primary,
        TerritoryMapTileCell fallback,
        float blend
) {
    public static TerritoryMapTileSelection empty() {
        return new TerritoryMapTileSelection(null, null, 1.0F);
    }
}
