package net.zic.guildengine.client.map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class GuildMapTerrainSampler {

    private static final int SAMPLE_RADIUS_CHUNKS = 10;
    private static final int CHUNKS_PER_TICK = 1;
    private static final int DISCOVERY_INTERVAL_TICKS = 10;
    private static final long RESAMPLE_INTERVAL_TICKS = 20L * 45L;
    private static final int SURFACE_SCAN_DEPTH = 10;
    private static final int FLUID_DEPTH_LIMIT = 14;
    private static final int SHADE_GRID = 18;
    private static final Map<ChunkSampleKey, Long> LAST_SAMPLED = new HashMap<>();
    private static final ArrayDeque<ChunkSampleKey> QUEUE = new ArrayDeque<>();
    private static final Set<ChunkSampleKey> QUEUED = new HashSet<>();
    private static long nextDiscoveryTick;
    private static int lastCenterChunkX = Integer.MIN_VALUE;
    private static int lastCenterChunkZ = Integer.MIN_VALUE;
    private static String lastDimensionId = "";

    private GuildMapTerrainSampler() {
    }

    public static void reset() {
        LAST_SAMPLED.clear();
        QUEUE.clear();
        QUEUED.clear();
        nextDiscoveryTick = 0L;
        lastCenterChunkX = Integer.MIN_VALUE;
        lastCenterChunkZ = Integer.MIN_VALUE;
        lastDimensionId = "";
    }

    public static void tick(Minecraft minecraft) {
        if (minecraft.player == null || minecraft.level == null) {
            return;
        }

        ClientLevel level = minecraft.level;
        int centerChunkX = minecraft.player.blockPosition().getX() >> 4;
        int centerChunkZ = minecraft.player.blockPosition().getZ() >> 4;
        String dimensionId = level.dimension().identifier().toString();
        long gameTime = level.getGameTime();
        boolean movedChunk = centerChunkX != lastCenterChunkX || centerChunkZ != lastCenterChunkZ;
        boolean changedDimension = !dimensionId.equals(lastDimensionId);

        if (changedDimension || movedChunk) {
            QUEUE.clear();
            QUEUED.clear();
        }

        if (changedDimension || movedChunk || gameTime >= nextDiscoveryTick || QUEUE.isEmpty()) {
            discoverLoadedChunks(level, dimensionId, centerChunkX, centerChunkZ, gameTime);
            lastCenterChunkX = centerChunkX;
            lastCenterChunkZ = centerChunkZ;
            lastDimensionId = dimensionId;
            nextDiscoveryTick = gameTime + DISCOVERY_INTERVAL_TICKS;
        }

        int completed = 0;
        while (completed < CHUNKS_PER_TICK && !QUEUE.isEmpty()) {
            ChunkSampleKey key = QUEUE.removeFirst();
            QUEUED.remove(key);
            if (!dimensionId.equals(key.dimensionId())
                    || Math.abs(key.chunkX() - centerChunkX) > SAMPLE_RADIUS_CHUNKS
                    || Math.abs(key.chunkZ() - centerChunkZ) > SAMPLE_RADIUS_CHUNKS) {
                continue;
            }

            long last = LAST_SAMPLED.getOrDefault(key, Long.MIN_VALUE / 2L);
            if (gameTime - last < RESAMPLE_INTERVAL_TICKS) {
                continue;
            }

            LevelChunk chunk = level.getChunkSource().getChunkNow(key.chunkX(), key.chunkZ());
            if (chunk == null) {
                continue;
            }

            GuildMapTileStore.updateChunk(
                    dimensionId,
                    key.chunkX(),
                    key.chunkZ(),
                    sampleChunk(level, key.chunkX(), key.chunkZ())
            );
            LAST_SAMPLED.put(key, gameTime);
            completed++;
        }
    }

    private static void discoverLoadedChunks(
            ClientLevel level,
            String dimensionId,
            int centerChunkX,
            int centerChunkZ,
            long gameTime
    ) {
        List<ChunkSampleKey> discovered = new ArrayList<>();
        for (int dz = -SAMPLE_RADIUS_CHUNKS; dz <= SAMPLE_RADIUS_CHUNKS; dz++) {
            for (int dx = -SAMPLE_RADIUS_CHUNKS; dx <= SAMPLE_RADIUS_CHUNKS; dx++) {
                int chunkX = centerChunkX + dx;
                int chunkZ = centerChunkZ + dz;
                ChunkSampleKey key = new ChunkSampleKey(dimensionId, chunkX, chunkZ);
                long last = LAST_SAMPLED.getOrDefault(key, Long.MIN_VALUE / 2L);
                if (gameTime - last < RESAMPLE_INTERVAL_TICKS || QUEUED.contains(key)) {
                    continue;
                }
                if (level.getChunkSource().getChunkNow(chunkX, chunkZ) != null) {
                    discovered.add(key);
                }
            }
        }

        discovered.sort(Comparator.comparingInt(key -> distanceSquared(
                key.chunkX(),
                key.chunkZ(),
                centerChunkX,
                centerChunkZ
        )));
        for (ChunkSampleKey key : discovered) {
            if (QUEUED.add(key)) {
                QUEUE.addLast(key);
            }
        }
    }

    private static int[] sampleChunk(ClientLevel level, int chunkX, int chunkZ) {
        int[] pixels = new int[256];
        int[] heights = new int[SHADE_GRID * SHADE_GRID];
        int[] baseColors = new int[256];
        int[] fluidDepths = new int[256];
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (int sampleZ = -1; sampleZ <= 16; sampleZ++) {
            for (int sampleX = -1; sampleX <= 16; sampleX++) {
                int blockX = (chunkX << 4) + sampleX;
                int blockZ = (chunkZ << 4) + sampleZ;
                int topY = surfaceY(level, blockX, blockZ);
                int shadeIndex = (sampleZ + 1) * SHADE_GRID + sampleX + 1;

                if (sampleX >= 0 && sampleX < 16 && sampleZ >= 0 && sampleZ < 16) {
                    Sample sample = sampleVisible(level, cursor, blockX, blockZ, topY);
                    int pixelIndex = sampleZ * 16 + sampleX;
                    heights[shadeIndex] = sample.height();
                    baseColors[pixelIndex] = sample.color();
                    fluidDepths[pixelIndex] = sample.fluidDepth();
                } else {
                    heights[shadeIndex] = topY;
                }
            }
        }

        for (int localZ = 0; localZ < 16; localZ++) {
            for (int localX = 0; localX < 16; localX++) {
                int pixelIndex = localZ * 16 + localX;
                int shadeIndex = (localZ + 1) * SHADE_GRID + localX + 1;
                int west = heights[shadeIndex - 1];
                int east = heights[shadeIndex + 1];
                int north = heights[shadeIndex - SHADE_GRID];
                int south = heights[shadeIndex + SHADE_GRID];
                int directionalSlope = (west - east) + (north - south);
                int reliefShade = clamp(directionalSlope * 3, -44, 44);
                int elevationShade = clamp((heights[shadeIndex] - level.getSeaLevel()) / 3, -10, 22);
                int depthShade = -Math.min(34, fluidDepths[pixelIndex] * 3);
                pixels[pixelIndex] = GuildMapColors.shade(
                        baseColors[pixelIndex],
                        reliefShade + elevationShade + depthShade
                );
            }
        }

        return pixels;
    }

    private static int surfaceY(ClientLevel level, int blockX, int blockZ) {
        int topY = level.getHeight(Heightmap.Types.WORLD_SURFACE, blockX, blockZ) - 1;
        return Math.max(level.getMinY(), Math.min(level.getMaxY() - 1, topY));
    }

    private static Sample sampleVisible(
            ClientLevel level,
            BlockPos.MutableBlockPos cursor,
            int blockX,
            int blockZ,
            int startY
    ) {
        int minimumY = Math.max(level.getMinY(), startY - SURFACE_SCAN_DEPTH);
        Sample fallback = null;

        for (int y = startY; y >= minimumY; y--) {
            cursor.set(blockX, y, blockZ);
            BlockState state = level.getBlockState(cursor);
            if (state.isAir()) {
                continue;
            }

            int color = terrainColor(level, cursor, state);
            int fluidDepth = state.getFluidState().isEmpty()
                    ? 0
                    : fluidDepth(level, blockX, blockZ, y);
            Sample sample = new Sample(color, y, fluidDepth);
            if (fallback == null) {
                fallback = sample;
            }

            MapColor mapColor = state.getMapColor(level, cursor);
            if (mapColor != MapColor.NONE || !state.getFluidState().isEmpty()) {
                return sample;
            }
        }

        return fallback == null ? new Sample(0xFF17191B, startY, 0) : fallback;
    }

    private static int fluidDepth(ClientLevel level, int blockX, int blockZ, int surfaceY) {
        int floorY = level.getHeight(Heightmap.Types.OCEAN_FLOOR, blockX, blockZ) - 1;
        return Math.max(0, Math.min(FLUID_DEPTH_LIMIT, surfaceY - floorY));
    }

    private static int terrainColor(ClientLevel level, BlockPos position, BlockState state) {
        MapColor mapColor = state.getMapColor(level, position);
        if (mapColor != null && mapColor != MapColor.NONE && mapColor.col != 0) {
            return 0xFF000000 | mapColor.col;
        }

        var blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        String id = blockId == null ? "" : blockId.toString();
        if (id.contains("water")) return 0xFF376E9D;
        if (id.contains("lava")) return 0xFFD66A25;
        if (id.contains("snow") || id.contains("ice")) return 0xFFDDEAF0;
        if (id.contains("sand")) return 0xFFD6C487;
        if (id.contains("gravel")) return 0xFF817C72;
        if (id.contains("stone") || id.contains("deepslate") || id.contains("ore")) return 0xFF737066;
        if (id.contains("dirt") || id.contains("mud") || id.contains("podzol")) return 0xFF6A4B30;
        if (id.contains("log") || id.contains("wood") || id.contains("stem")) return 0xFF755333;
        if (id.contains("leaves") || id.contains("moss") || id.contains("vine")) return 0xFF326E35;
        if (id.contains("grass") || id.contains("fern") || id.contains("flower")) return 0xFF4D8B39;
        if (id.contains("netherrack") || id.contains("nylium")) return 0xFF7B2E30;
        if (id.contains("end_stone")) return 0xFFD7D19A;
        return 0xFF686864;
    }

    private static int distanceSquared(int x, int z, int centerX, int centerZ) {
        int dx = x - centerX;
        int dz = z - centerZ;
        return dx * dx + dz * dz;
    }

    private static int clamp(int value, int minimum, int maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }

    private record ChunkSampleKey(String dimensionId, int chunkX, int chunkZ) {
    }

    private record Sample(int color, int height, int fluidDepth) {
    }
}
