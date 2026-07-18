package net.zic.guildengine.client.ui;

import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class TerritoryAtlasTerrainCache {

    private static final int MAX_ENTRIES = 4096;
    private static final Map<Key, Terrain> CACHE = new LinkedHashMap<>(MAX_ENTRIES, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Key, Terrain> eldest) {
            return size() > MAX_ENTRIES;
        }
    };

    private TerritoryAtlasTerrainCache() {
    }

    public static Terrain resolve(String dimensionId, OrganizationDashboardPayload.TerritoryMapChunkView view) {
        Key key = new Key(dimensionId, view.chunkX(), view.chunkZ());
        Terrain terrain = new Terrain(
                view.terrainColor(),
                view.terrainHeight(),
                view.terrainBlockId(),
                view.terrainLoaded(),
                view.terrainPixels()
        );

        synchronized (CACHE) {
            if (view.terrainLoaded()) {
                CACHE.put(key, terrain);
                return terrain;
            }

            Terrain cached = CACHE.get(key);
            return cached == null ? terrain : cached.asCached();
        }
    }

    public static Terrain find(String dimensionId, int chunkX, int chunkZ) {
        synchronized (CACHE) {
            Terrain terrain = CACHE.get(new Key(dimensionId, chunkX, chunkZ));
            return terrain == null ? null : terrain.asCached();
        }
    }

    public static void clear() {
        synchronized (CACHE) {
            CACHE.clear();
        }
    }

    public record Terrain(
            int color,
            int height,
            String blockId,
            boolean loaded,
            List<Integer> pixels
    ) {
        public Terrain {
            pixels = pixels == null ? List.of() : List.copyOf(pixels);
        }

        private Terrain asCached() {
            return new Terrain(color, height, blockId, false, pixels);
        }
    }

    private record Key(String dimensionId, int chunkX, int chunkZ) {
    }
}
