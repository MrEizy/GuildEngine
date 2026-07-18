package net.zic.guildengine.client.ui.map.tile;

import net.zic.guildengine.client.ui.TerritoryAtlasTerrainCache;

public record TerritoryMapTileCell(
        int chunkX,
        int chunkZ,
        boolean explored,
        TerritoryAtlasTerrainCache.Terrain terrain
) {
}
