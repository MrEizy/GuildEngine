package net.zic.guildengine.client.ui.map.tile;

public record TerritoryMapTileKey(
        String dimensionId,
        int tileX,
        int tileZ,
        int samplesPerChunk
) {
    public TerritoryMapTileKey {
        dimensionId = dimensionId == null ? "" : dimensionId;
        samplesPerChunk = Math.max(1, samplesPerChunk);
    }
}
