package net.zic.guildengine.client.ui.map.tile;

public record TerritoryMapTileKey(
        String dimensionId,
        int tileX,
        int tileZ
) {
    public TerritoryMapTileKey {
        dimensionId = dimensionId == null ? "" : dimensionId;
    }
}
