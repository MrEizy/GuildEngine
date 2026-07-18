package net.zic.guildengine.client.ui.map.tile;

import net.zic.guildengine.client.ui.TerritoryAtlasTerrainCache;
import net.zic.guildengine.config.ClientConfig;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

import java.util.LinkedHashMap;
import java.util.Map;

public final class TerritoryMapTileCache {

    private static final long LOD_BLEND_NANOS = 140_000_000L;
    private static final int MAX_RENDER_STATES = 16384;
    private static final int[] SAMPLE_LEVELS = {16, 8, 4, 2, 1};
    private static final Map<TerritoryMapTileKey, TerritoryMapTile> CACHE = new LinkedHashMap<>(512, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<TerritoryMapTileKey, TerritoryMapTile> eldest) {
            return size() > maximumTiles();
        }
    };
    private static final Map<CellKey, RenderState> RENDER_STATES = new LinkedHashMap<>(1024, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<CellKey, RenderState> eldest) {
            return size() > MAX_RENDER_STATES;
        }
    };

    private static long hits;
    private static long misses;

    private TerritoryMapTileCache() {
    }

    public static void ingest(OrganizationDashboardPayload payload) {
        if (payload == null || !payload.territoryMapIncluded()) {
            return;
        }

        long receivedNanos = System.nanoTime();
        synchronized (CACHE) {
            for (OrganizationDashboardPayload.TerritoryMapChunkView chunk : payload.territoryMapChunks()) {
                int samples = TerritoryAtlasTerrainCache.sampleCount(chunk.terrainPixels().size());
                TerritoryMapTile tile = tile(
                        payload.territoryMapDimensionId(),
                        chunk.chunkX(),
                        chunk.chunkZ(),
                        samples,
                        true
                );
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
                        samples,
                        receivedNanos,
                        terrain
                ));
            }
        }
    }

    public static TerritoryMapTile tile(String dimensionId, int tileX, int tileZ, int samplesPerChunk) {
        synchronized (CACHE) {
            return CACHE.get(new TerritoryMapTileKey(dimensionId, tileX, tileZ, samplesPerChunk));
        }
    }

    public static TerritoryMapTileCell cell(String dimensionId, int chunkX, int chunkZ) {
        return selection(dimensionId, chunkX, chunkZ, 16).primary();
    }

    public static TerritoryMapTileSelection selection(
            String dimensionId,
            int chunkX,
            int chunkZ,
            int preferredSamples
    ) {
        synchronized (CACHE) {
            int preferred = nearestLevel(preferredSamples);
            CellKey key = new CellKey(dimensionId, chunkX, chunkZ);
            RenderState state = RENDER_STATES.get(key);
            TerritoryMapTileCell exact = cellAtLevel(dimensionId, chunkX, chunkZ, preferred);
            TerritoryMapTileCell active = state == null
                    ? null
                    : cellAtLevel(dimensionId, chunkX, chunkZ, state.activeSamples);
            TerritoryMapTileCell desired = exact != null
                    ? exact
                    : active != null
                    ? active
                    : closestCell(dimensionId, chunkX, chunkZ, preferred);

            if (desired == null) {
                misses++;
                RENDER_STATES.remove(key);
                return TerritoryMapTileSelection.empty();
            }

            hits++;
            long now = System.nanoTime();
            if (state == null) {
                state = new RenderState(desired.samplesPerChunk());
                RENDER_STATES.put(key, state);
            } else if (state.activeSamples != desired.samplesPerChunk()) {
                TerritoryMapTileCell previous = cellAtLevel(
                        dimensionId,
                        chunkX,
                        chunkZ,
                        state.activeSamples
                );
                if (smoothLod()
                        && previous != null
                        && desired.samplesPerChunk() > previous.samplesPerChunk()) {
                    state.previousSamples = previous.samplesPerChunk();
                    state.activeSamples = desired.samplesPerChunk();
                    state.transitionStartNanos = now;
                } else {
                    state.activeSamples = desired.samplesPerChunk();
                    state.previousSamples = 0;
                    state.transitionStartNanos = 0L;
                }
            }

            TerritoryMapTileCell primary = cellAtLevel(
                    dimensionId,
                    chunkX,
                    chunkZ,
                    state.activeSamples
            );
            if (primary == null) {
                primary = desired;
                state.activeSamples = desired.samplesPerChunk();
                state.previousSamples = 0;
                state.transitionStartNanos = 0L;
            }

            TerritoryMapTileCell fallback = null;
            float blend = 1.0F;
            if (state.transitionStartNanos != 0L) {
                fallback = cellAtLevel(
                        dimensionId,
                        chunkX,
                        chunkZ,
                        state.previousSamples
                );
                float progress = Math.max(0.0F, Math.min(
                        1.0F,
                        (now - state.transitionStartNanos) / (float) LOD_BLEND_NANOS
                ));
                if (fallback == null || progress >= 1.0F) {
                    fallback = null;
                    state.previousSamples = 0;
                    state.transitionStartNanos = 0L;
                } else {
                    blend = progress;
                }
            }

            return new TerritoryMapTileSelection(primary, fallback, blend);
        }
    }

    public static boolean explored(String dimensionId, int chunkX, int chunkZ) {
        TerritoryMapTileCell cell = selection(dimensionId, chunkX, chunkZ, 4).primary();
        return cell != null && cell.explored();
    }

    public static Snapshot snapshot() {
        synchronized (CACHE) {
            return new Snapshot(CACHE.size(), maximumTiles(), hits, misses);
        }
    }

    public static void trimToLimit() {
        synchronized (CACHE) {
            while (CACHE.size() > maximumTiles()) {
                var iterator = CACHE.keySet().iterator();
                if (!iterator.hasNext()) {
                    return;
                }
                iterator.next();
                iterator.remove();
            }
        }
    }

    public static void invalidateDimension(String dimensionId) {
        synchronized (CACHE) {
            CACHE.keySet().removeIf(key -> key.dimensionId().equals(dimensionId));
            RENDER_STATES.keySet().removeIf(key -> key.dimensionId().equals(dimensionId));
        }
    }

    public static void clear() {
        synchronized (CACHE) {
            CACHE.clear();
            RENDER_STATES.clear();
            hits = 0L;
            misses = 0L;
        }
    }

    private static TerritoryMapTile tile(
            String dimensionId,
            int chunkX,
            int chunkZ,
            int samplesPerChunk,
            boolean create
    ) {
        int tileX = Math.floorDiv(chunkX, TerritoryMapTile.SIZE_CHUNKS);
        int tileZ = Math.floorDiv(chunkZ, TerritoryMapTile.SIZE_CHUNKS);
        TerritoryMapTileKey key = new TerritoryMapTileKey(dimensionId, tileX, tileZ, samplesPerChunk);
        TerritoryMapTile tile = CACHE.get(key);
        if (tile == null && create) {
            tile = new TerritoryMapTile(key);
            CACHE.put(key, tile);
        }
        return tile;
    }

    private static TerritoryMapTileCell cellAtLevel(
            String dimensionId,
            int chunkX,
            int chunkZ,
            int samples
    ) {
        TerritoryMapTile tile = tile(dimensionId, chunkX, chunkZ, samples, false);
        return tile == null ? null : tile.cell(chunkX, chunkZ);
    }

    private static TerritoryMapTileCell closestCell(
            String dimensionId,
            int chunkX,
            int chunkZ,
            int preferredSamples
    ) {
        for (int samples : orderedLevels(preferredSamples)) {
            TerritoryMapTileCell candidate = cellAtLevel(dimensionId, chunkX, chunkZ, samples);
            if (candidate != null) {
                return candidate;
            }
        }
        return null;
    }

    private static int[] orderedLevels(int preferredSamples) {
        int preferred = nearestLevel(preferredSamples);
        return switch (preferred) {
            case 16 -> new int[]{16, 8, 4, 2, 1};
            case 8 -> new int[]{8, 16, 4, 2, 1};
            case 4 -> new int[]{4, 8, 2, 16, 1};
            case 2 -> new int[]{2, 4, 1, 8, 16};
            default -> new int[]{1, 2, 4, 8, 16};
        };
    }

    private static int nearestLevel(int samples) {
        int nearest = SAMPLE_LEVELS[0];
        int difference = Math.abs(samples - nearest);
        for (int level : SAMPLE_LEVELS) {
            int current = Math.abs(samples - level);
            if (current < difference) {
                nearest = level;
                difference = current;
            }
        }
        return nearest;
    }

    private static int maximumTiles() {
        return Math.min(
                ClientConfig.TERRITORY_MAP_QUALITY.get().recommendedTileCapacity(),
                ClientConfig.TERRITORY_MAP_TILE_CACHE_ENTRIES.get()
        );
    }

    private static boolean smoothLod() {
        return ClientConfig.TERRITORY_MAP_SMOOTH_LOD.get()
                && ClientConfig.TERRITORY_MAP_QUALITY.get().smoothLod();
    }

    private static boolean hasTerrain(TerritoryAtlasTerrainCache.Terrain terrain) {
        return terrain != null
                && (terrain.loaded()
                || terrain.color() != 0
                || !terrain.blockId().isBlank()
                || !terrain.pixels().isEmpty());
    }

    private record CellKey(String dimensionId, int chunkX, int chunkZ) {
    }

    private static final class RenderState {

        private int activeSamples;
        private int previousSamples;
        private long transitionStartNanos;

        private RenderState(int activeSamples) {
            this.activeSamples = activeSamples;
        }
    }

    public record Snapshot(int tiles, int maximumTiles, long hits, long misses) {
        public double hitRate() {
            long total = hits + misses;
            return total == 0L ? 0.0D : hits * 100.0D / total;
        }
    }
}
