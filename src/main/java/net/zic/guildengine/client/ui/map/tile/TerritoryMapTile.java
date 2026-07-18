package net.zic.guildengine.client.ui.map.tile;

import java.util.HashMap;
import java.util.Map;

public final class TerritoryMapTile {

    public static final int SIZE_CHUNKS = 8;

    private final TerritoryMapTileKey key;
    private final Map<Long, TerritoryMapTileCell> cells = new HashMap<>();

    public TerritoryMapTile(TerritoryMapTileKey key) {
        this.key = key;
    }

    public TerritoryMapTileKey key() {
        return key;
    }

    public TerritoryMapTileCell cell(int chunkX, int chunkZ) {
        return cells.get(chunkKey(chunkX, chunkZ));
    }

    public void put(TerritoryMapTileCell cell) {
        cells.put(chunkKey(cell.chunkX(), cell.chunkZ()), cell);
    }

    public int minimumChunkX() {
        return key.tileX() * SIZE_CHUNKS;
    }

    public int maximumChunkX() {
        return minimumChunkX() + SIZE_CHUNKS - 1;
    }

    public int minimumChunkZ() {
        return key.tileZ() * SIZE_CHUNKS;
    }

    public int maximumChunkZ() {
        return minimumChunkZ() + SIZE_CHUNKS - 1;
    }

    private static long chunkKey(int chunkX, int chunkZ) {
        return ((long) chunkX << 32) ^ (chunkZ & 0xFFFFFFFFL);
    }
}
