package net.zic.guildengine.client.map;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.zic.guildengine.GuildEngine;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class GuildMapTileStore {

    public static final int TILE_PIXELS = 256;
    public static final int CHUNKS_PER_BASE_TILE = 16;
    public static final int MAX_LOD = 4;
    private static final int MEMORY_TILE_LIMIT = 640;
    private static final int MISSING_TILE_LIMIT = 4096;
    private static final int MAX_SAVES_SCHEDULED_PER_TICK = 2;
    private static final String CACHE_FORMAT_DIRECTORY = "v2";
    private static final long SAVE_DEBOUNCE_NANOS = 1_500_000_000L;
    private static final LinkedHashMap<GuildMapTileKey, int[]> MEMORY = new LinkedHashMap<>(128, 0.75F, true);
    private static final Set<GuildMapTileKey> DIRTY = new LinkedHashSet<>();
    private static final Set<GuildMapTileKey> SAVING = new LinkedHashSet<>();
    private static final Set<GuildMapTileKey> LOADING = new LinkedHashSet<>();
    private static final Set<GuildMapTileKey> MISSING = new LinkedHashSet<>();
    private static final Map<GuildMapTileKey, Long> VERSIONS = new LinkedHashMap<>();
    private static final Map<GuildMapTileKey, Long> DIRTY_SINCE = new LinkedHashMap<>();
    private static final ExecutorService IO = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "GuildEngine Map IO");
        thread.setDaemon(true);
        return thread;
    });
    private static String sessionKey = "";

    private GuildMapTileStore() {
    }

    public static synchronized void setSessionKey(String newSessionKey) {
        String accepted = normalizeWorldId(newSessionKey);
        if (accepted.isBlank() || sessionKey.equals(accepted)) {
            return;
        }
        flushAll();
        clearTransientState();
        sessionKey = accepted;
    }

    public static synchronized void clearSession() {
        flushAll();
        sessionKey = "";
        clearTransientState();
    }

    public static synchronized int[] resolve(GuildMapTileKey key) {
        if (sessionKey.isBlank()) {
            return null;
        }
        int[] cached = MEMORY.get(key);
        if (cached != null) {
            return cached;
        }
        if (MISSING.contains(key)) {
            return null;
        }
        int[] loaded = load(pathFor(key));
        if (loaded != null) {
            remember(key, loaded);
        } else {
            rememberMissing(key);
        }
        return loaded;
    }

    public static synchronized int[] resolveForRender(GuildMapTileKey key) {
        if (sessionKey.isBlank()) {
            return null;
        }
        int[] cached = MEMORY.get(key);
        if (cached != null) {
            return cached;
        }
        if (MISSING.contains(key)) {
            return null;
        }
        if (LOADING.add(key)) {
            String requestedSession = sessionKey;
            Path path = pathFor(key);
            IO.execute(() -> {
                int[] loaded = load(path);
                synchronized (GuildMapTileStore.class) {
                    LOADING.remove(key);
                    if (!requestedSession.equals(sessionKey)) {
                        return;
                    }
                    if (loaded != null && !MEMORY.containsKey(key)) {
                        remember(key, loaded);
                    } else if (loaded == null) {
                        rememberMissing(key);
                    }
                }
            });
        }
        return null;
    }

    public static synchronized void updateChunk(String dimensionId, int chunkX, int chunkZ, int[] chunkPixels) {
        if (sessionKey.isBlank() || chunkPixels == null || chunkPixels.length != 256) {
            return;
        }

        int tileX = Math.floorDiv(chunkX, CHUNKS_PER_BASE_TILE);
        int tileZ = Math.floorDiv(chunkZ, CHUNKS_PER_BASE_TILE);
        GuildMapTileKey key = new GuildMapTileKey(dimensionId, 0, tileX, tileZ);
        int[] tile = resolve(key);
        if (tile == null) {
            tile = new int[TILE_PIXELS * TILE_PIXELS];
            remember(key, tile);
        }

        int chunkOffsetX = Math.floorMod(chunkX, CHUNKS_PER_BASE_TILE) * 16;
        int chunkOffsetZ = Math.floorMod(chunkZ, CHUNKS_PER_BASE_TILE) * 16;
        for (int z = 0; z < 16; z++) {
            System.arraycopy(chunkPixels, z * 16, tile, (chunkOffsetZ + z) * TILE_PIXELS + chunkOffsetX, 16);
        }

        markDirty(key);
        rebuildParents(key, chunkOffsetX, chunkOffsetZ, 16, 16);
    }

    public static synchronized void tick() {
        if (!DIRTY.isEmpty()) {
            long now = System.nanoTime();
            int scheduled = 0;
            for (GuildMapTileKey key : Set.copyOf(DIRTY)) {
                if (scheduled >= MAX_SAVES_SCHEDULED_PER_TICK) {
                    break;
                }
                if (SAVING.contains(key) || now - DIRTY_SINCE.getOrDefault(key, now) < SAVE_DEBOUNCE_NANOS) {
                    continue;
                }
                int[] pixels = MEMORY.get(key);
                if (pixels == null) {
                    DIRTY.remove(key);
                    DIRTY_SINCE.remove(key);
                    continue;
                }
                scheduleSave(key, pixels);
                scheduled++;
            }
        }
        trimMemory();
    }

    public static synchronized void flushAll() {
        for (GuildMapTileKey key : Set.copyOf(DIRTY)) {
            int[] pixels = MEMORY.get(key);
            if (pixels != null) {
                save(pathFor(key), pixels.clone());
            }
        }
        DIRTY.clear();
        DIRTY_SINCE.clear();
    }

    private static void clearTransientState() {
        MEMORY.clear();
        DIRTY.clear();
        SAVING.clear();
        LOADING.clear();
        MISSING.clear();
        VERSIONS.clear();
        DIRTY_SINCE.clear();
        GuildMapTextureCache.clear();
    }

    private static void scheduleSave(GuildMapTileKey key, int[] pixels) {
        long version = VERSIONS.getOrDefault(key, 0L);
        String requestedSession = sessionKey;
        Path path = pathFor(key);
        int[] snapshot = pixels.clone();
        Path temporary = temporaryPath(path, version);
        SAVING.add(key);
        IO.execute(() -> {
            boolean written = writeImage(temporary, snapshot);
            synchronized (GuildMapTileStore.class) {
                SAVING.remove(key);
                boolean current = requestedSession.equals(sessionKey)
                        && DIRTY.contains(key)
                        && VERSIONS.getOrDefault(key, 0L) == version;
                if (written && current && replaceFile(temporary, path)) {
                    DIRTY.remove(key);
                    DIRTY_SINCE.remove(key);
                } else {
                    deleteQuietly(temporary);
                }
                trimMemory();
            }
        });
    }

    private static void rebuildParents(
            GuildMapTileKey childKey,
            int changedX,
            int changedZ,
            int changedWidth,
            int changedHeight
    ) {
        GuildMapTileKey currentKey = childKey;
        int[] currentPixels = MEMORY.get(currentKey);
        int regionX = changedX;
        int regionZ = changedZ;
        int regionWidth = changedWidth;
        int regionHeight = changedHeight;

        while (currentPixels != null && currentKey.lod() < MAX_LOD) {
            GuildMapTileKey parentKey = currentKey.parent();
            int[] parentPixels = resolve(parentKey);
            if (parentPixels == null) {
                parentPixels = new int[TILE_PIXELS * TILE_PIXELS];
                remember(parentKey, parentPixels);
            }

            int quadrantX = Math.floorMod(currentKey.tileX(), 2) * (TILE_PIXELS / 2);
            int quadrantZ = Math.floorMod(currentKey.tileZ(), 2) * (TILE_PIXELS / 2);
            int sourceStartX = Math.floorDiv(regionX, 2);
            int sourceStartZ = Math.floorDiv(regionZ, 2);
            int sourceEndX = Math.floorDiv(regionX + regionWidth + 1, 2);
            int sourceEndZ = Math.floorDiv(regionZ + regionHeight + 1, 2);

            for (int z = sourceStartZ; z < sourceEndZ; z++) {
                for (int x = sourceStartX; x < sourceEndX; x++) {
                    int parentX = quadrantX + x;
                    int parentZ = quadrantZ + z;
                    parentPixels[parentZ * TILE_PIXELS + parentX] = average2x2(currentPixels, x * 2, z * 2);
                }
            }

            markDirty(parentKey);
            regionX = quadrantX + sourceStartX;
            regionZ = quadrantZ + sourceStartZ;
            regionWidth = Math.max(1, sourceEndX - sourceStartX);
            regionHeight = Math.max(1, sourceEndZ - sourceStartZ);
            currentKey = parentKey;
            currentPixels = parentPixels;
        }
    }

    private static int average2x2(int[] source, int x, int z) {
        int first = source[z * TILE_PIXELS + x];
        int second = source[z * TILE_PIXELS + x + 1];
        int third = source[(z + 1) * TILE_PIXELS + x];
        int fourth = source[(z + 1) * TILE_PIXELS + x + 1];
        int count = 0;
        int red = 0;
        int green = 0;
        int blue = 0;
        if ((first >>> 24) != 0) { count++; red += (first >> 16) & 0xFF; green += (first >> 8) & 0xFF; blue += first & 0xFF; }
        if ((second >>> 24) != 0) { count++; red += (second >> 16) & 0xFF; green += (second >> 8) & 0xFF; blue += second & 0xFF; }
        if ((third >>> 24) != 0) { count++; red += (third >> 16) & 0xFF; green += (third >> 8) & 0xFF; blue += third & 0xFF; }
        if ((fourth >>> 24) != 0) { count++; red += (fourth >> 16) & 0xFF; green += (fourth >> 8) & 0xFF; blue += fourth & 0xFF; }
        if (count == 0) {
            return 0;
        }
        return 0xFF000000 | (red / count) << 16 | (green / count) << 8 | blue / count;
    }

    private static void rememberMissing(GuildMapTileKey key) {
        MISSING.add(key);
        while (MISSING.size() > MISSING_TILE_LIMIT) {
            MISSING.remove(MISSING.iterator().next());
        }
    }

    private static void markDirty(GuildMapTileKey key) {
        MISSING.remove(key);
        DIRTY.add(key);
        DIRTY_SINCE.put(key, System.nanoTime());
        VERSIONS.put(key, VERSIONS.getOrDefault(key, 0L) + 1L);
        GuildMapTextureCache.invalidate(key);
    }

    private static void remember(GuildMapTileKey key, int[] pixels) {
        MISSING.remove(key);
        MEMORY.put(key, pixels);
        trimMemory();
    }

    private static void trimMemory() {
        while (MEMORY.size() > MEMORY_TILE_LIMIT) {
            GuildMapTileKey removable = null;
            for (GuildMapTileKey candidate : MEMORY.keySet()) {
                if (!DIRTY.contains(candidate) && !SAVING.contains(candidate) && !LOADING.contains(candidate)) {
                    removable = candidate;
                    break;
                }
            }
            if (removable == null) {
                return;
            }
            MEMORY.remove(removable);
            VERSIONS.remove(removable);
            GuildMapTextureCache.invalidate(removable);
        }
    }

    private static int[] load(Path path) {
        if (!Files.isRegularFile(path)) {
            return null;
        }
        try (InputStream input = Files.newInputStream(path); NativeImage image = NativeImage.read(input)) {
            if (image.getWidth() != TILE_PIXELS || image.getHeight() != TILE_PIXELS) {
                return null;
            }
            int[] pixels = new int[TILE_PIXELS * TILE_PIXELS];
            for (int z = 0; z < TILE_PIXELS; z++) {
                for (int x = 0; x < TILE_PIXELS; x++) {
                    pixels[z * TILE_PIXELS + x] = image.getPixel(x, z);
                }
            }
            return pixels;
        } catch (IOException | RuntimeException exception) {
            GuildEngine.LOGGER.warn("Unable to load GuildEngine map tile {}", path, exception);
            return null;
        }
    }

    private static boolean save(Path path, int[] pixels) {
        Path temporary = temporaryPath(path, System.nanoTime());
        if (!writeImage(temporary, pixels)) {
            return false;
        }
        if (replaceFile(temporary, path)) {
            return true;
        }
        deleteQuietly(temporary);
        return false;
    }

    private static boolean writeImage(Path path, int[] pixels) {
        try {
            Files.createDirectories(path.getParent());
            try (NativeImage image = new NativeImage(TILE_PIXELS, TILE_PIXELS, false)) {
                for (int z = 0; z < TILE_PIXELS; z++) {
                    for (int x = 0; x < TILE_PIXELS; x++) {
                        image.setPixel(x, z, pixels[z * TILE_PIXELS + x]);
                    }
                }
                image.writeToFile(path);
            }
            return true;
        } catch (IOException | RuntimeException exception) {
            GuildEngine.LOGGER.warn("Unable to write GuildEngine map tile {}", path, exception);
            deleteQuietly(path);
            return false;
        }
    }

    private static boolean replaceFile(Path source, Path target) {
        try {
            Files.createDirectories(target.getParent());
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException exception) {
            GuildEngine.LOGGER.warn("Unable to commit GuildEngine map tile {}", target, exception);
            return false;
        }
    }

    private static Path temporaryPath(Path target, long token) {
        return target.resolveSibling(target.getFileName() + ".tmp." + Long.toUnsignedString(token));
    }

    private static void deleteQuietly(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
        }
    }

    private static Path pathFor(GuildMapTileKey key) {
        return Minecraft.getInstance().gameDirectory.toPath()
                .resolve("guildengine")
                .resolve("maps")
                .resolve(CACHE_FORMAT_DIRECTORY)
                .resolve(sessionKey)
                .resolve(sanitize(key.dimensionId()))
                .resolve("lod_" + key.lod())
                .resolve(key.tileX() + "_" + key.tileZ() + ".png");
    }

    private static String normalizeWorldId(String value) {
        try {
            return UUID.fromString(value).toString();
        } catch (IllegalArgumentException | NullPointerException ignored) {
            return "";
        }
    }

    private static String sanitize(String value) {
        String clean = value.toLowerCase().replaceAll("[^a-z0-9._-]+", "_");
        if (clean.isBlank()) {
            clean = "unknown";
        }
        return clean + "_" + Integer.toHexString(value.hashCode());
    }
}
