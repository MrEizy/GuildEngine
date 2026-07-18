package net.zic.guildengine.client.ui;

import net.zic.guildengine.config.ClientConfig;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class TerritoryAtlasTerrainCache {

    private static final Map<Key, Terrain> CACHE = new LinkedHashMap<>(8192, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Key, Terrain> eldest) {
            return size() > maximumEntries();
        }
    };

    private TerritoryAtlasTerrainCache() {
    }

    public static Terrain resolve(String dimensionId, OrganizationDashboardPayload.TerritoryMapChunkView view) {
        int samples = sampleCount(view.terrainPixels().size());
        Key key = new Key(dimensionId, view.chunkX(), view.chunkZ(), samples);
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

            Terrain cached = findInternal(dimensionId, view.chunkX(), view.chunkZ(), samples);
            return cached == null ? terrain : cached.asCached();
        }
    }

    public static Terrain find(String dimensionId, int chunkX, int chunkZ) {
        return find(dimensionId, chunkX, chunkZ, 16);
    }

    public static Terrain find(String dimensionId, int chunkX, int chunkZ, int preferredSamples) {
        synchronized (CACHE) {
            Terrain terrain = findInternal(dimensionId, chunkX, chunkZ, preferredSamples);
            return terrain == null ? null : terrain.asCached();
        }
    }

    public static void clear() {
        synchronized (CACHE) {
            CACHE.clear();
        }
    }

    public static int sampleCount(int pixelCount) {
        int samples = (int) Math.sqrt(Math.max(0, pixelCount));
        return samples > 0 && samples * samples == pixelCount ? samples : 1;
    }

    private static Terrain findInternal(String dimensionId, int chunkX, int chunkZ, int preferredSamples) {
        int[] order = sampleOrder(preferredSamples);
        for (int samples : order) {
            Terrain terrain = CACHE.get(new Key(dimensionId, chunkX, chunkZ, samples));
            if (terrain != null) {
                return terrain;
            }
        }
        return null;
    }

    private static int[] sampleOrder(int preferredSamples) {
        int accepted = nearestSampleLevel(preferredSamples);
        return switch (accepted) {
            case 16 -> new int[]{16, 8, 4, 2, 1};
            case 8 -> new int[]{8, 16, 4, 2, 1};
            case 4 -> new int[]{4, 8, 2, 16, 1};
            case 2 -> new int[]{2, 4, 1, 8, 16};
            default -> new int[]{1, 2, 4, 8, 16};
        };
    }

    private static int nearestSampleLevel(int samples) {
        if (samples >= 12) return 16;
        if (samples >= 6) return 8;
        if (samples >= 3) return 4;
        if (samples >= 2) return 2;
        return 1;
    }

    private static int maximumEntries() {
        return Math.max(4096, ClientConfig.TERRITORY_MAP_TILE_CACHE_ENTRIES.get() * 32);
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

    private record Key(String dimensionId, int chunkX, int chunkZ, int samplesPerChunk) {
    }
}
