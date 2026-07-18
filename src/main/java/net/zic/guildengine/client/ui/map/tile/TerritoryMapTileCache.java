package net.zic.guildengine.client.ui.map.tile;

import net.zic.guildengine.client.ui.TerritoryAtlasTerrainCache;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

import java.util.LinkedHashMap;
import java.util.Map;

public final class TerritoryMapTileCache {

    private static final int MAX_TILES = 256;
    private static final Map<TerritoryMapTileKey, TerritoryMapTile> CACHE = new LinkedHashMap<>(MAX_TILES, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<TerritoryMapTileKey, TerritoryMapTile> eldest) {
            return size() > MAX_TILES;
        }
    };

    private TerritoryMapTileCache() {
    }

    public static void ingest(OrganizationDashboardPayload payload) {
        if (payload == null || !payload.territoryMapIncluded()) {
            return;
        }

        synchronized (CACHE) {
            for (OrganizationDashboardPayload.TerritoryMapChunkView chunk : payload.territoryMapChunks()) {
                TerritoryMapTile tile = tile(payload.territoryMapDimensionId(), chunk.chunkX(), chunk.chunkZ(), true);
                TerritoryMapTileCell previous = tile.cell(chunk.chunkX(), chunk.chunkZ());
                TerritoryAtlasTerrainCache.Terrain terrain = null;

                if (chunk.explored()) {
                    terrain = TerritoryAtlasTerrainCache.resolve(payload.territoryMapDimensionId(), chunk);
                    if (!hasTerrain(terrain) && previous != null && previous.terrain() != null) {
                        terrain = previous.terrain();
                    }
                }

                tile.put(new TerritoryMapTileCell(
                        chunk.chunkX(),
                        chunk.chunkZ(),
                        chunk.explored(),
                        terrain
                ));
            }
        }
    }

    public static TerritoryMapTile tile(String dimensionId, int tileX, int tileZ) {
        synchronized (CACHE) {
            return CACHE.get(new TerritoryMapTileKey(dimensionId, tileX, tileZ));
        }
    }

    public static TerritoryMapTileCell cell(String dimensionId, int chunkX, int chunkZ) {
        synchronized (CACHE) {
            TerritoryMapTile tile = tile(dimensionId, chunkX, chunkZ, false);
            return tile == null ? null : tile.cell(chunkX, chunkZ);
        }
    }

    public static boolean explored(String dimensionId, int chunkX, int chunkZ) {
        TerritoryMapTileCell cell = cell(dimensionId, chunkX, chunkZ);
        return cell != null && cell.explored();
    }

    public static void invalidateDimension(String dimensionId) {
        synchronized (CACHE) {
            CACHE.keySet().removeIf(key -> key.dimensionId().equals(dimensionId));
        }
    }

    public static void clear() {
        synchronized (CACHE) {
            CACHE.clear();
        }
    }

    private static TerritoryMapTile tile(String dimensionId, int chunkX, int chunkZ, boolean create) {
        int tileX = Math.floorDiv(chunkX, TerritoryMapTile.SIZE_CHUNKS);
        int tileZ = Math.floorDiv(chunkZ, TerritoryMapTile.SIZE_CHUNKS);
        TerritoryMapTileKey key = new TerritoryMapTileKey(dimensionId, tileX, tileZ);
        TerritoryMapTile tile = CACHE.get(key);
        if (tile == null && create) {
            tile = new TerritoryMapTile(key);
            CACHE.put(key, tile);
        }
        return tile;
    }

    private static boolean hasTerrain(TerritoryAtlasTerrainCache.Terrain terrain) {
        return terrain != null
                && (terrain.loaded()
                || terrain.color() != 0
                || !terrain.blockId().isBlank()
                || !terrain.pixels().isEmpty());
    }
}
