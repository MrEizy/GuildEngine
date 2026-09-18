package net.zic.guildengine.client.map;

public record GuildMapTileKey(String dimensionId, int lod, int tileX, int tileZ) {

    public GuildMapTileKey {
        dimensionId = dimensionId == null ? "" : dimensionId;
        lod = Math.max(0, lod);
    }

    public int blocksPerTexel() {
        return 1 << lod;
    }

    public int worldSpan() {
        return GuildMapTileStore.TILE_PIXELS << lod;
    }

    public int minimumBlockX() {
        return tileX * worldSpan();
    }

    public int minimumBlockZ() {
        return tileZ * worldSpan();
    }

    public GuildMapTileKey parent() {
        return new GuildMapTileKey(dimensionId, lod + 1, Math.floorDiv(tileX, 2), Math.floorDiv(tileZ, 2));
    }
}
