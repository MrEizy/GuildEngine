package net.zic.guildengine.client.map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.HashMap;
import java.util.Map;

public final class GuildMapTerrainSampler {

    private static final int SAMPLE_RADIUS_CHUNKS = 10;
    private static final int CHUNKS_PER_TICK = 2;
    private static final long RESAMPLE_INTERVAL_TICKS = 20L * 45L;
    private static final int SURFACE_SCAN_DEPTH = 10;
    private static final Map<Long, Long> LAST_SAMPLED = new HashMap<>();
    private static int cursor;

    private GuildMapTerrainSampler() {
    }

    public static void reset() {
        LAST_SAMPLED.clear();
        cursor = 0;
    }

    public static void tick(Minecraft minecraft) {
        if (minecraft.player == null || minecraft.level == null) {
            return;
        }

        ClientLevel level = minecraft.level;
        int centerChunkX = minecraft.player.blockPosition().getX() >> 4;
        int centerChunkZ = minecraft.player.blockPosition().getZ() >> 4;
        int diameter = SAMPLE_RADIUS_CHUNKS * 2 + 1;
        int candidateCount = diameter * diameter;
        long gameTime = level.getGameTime();
        String dimensionId = level.dimension().identifier().toString();
        int completed = 0;
        int attempts = 0;

        while (completed < CHUNKS_PER_TICK && attempts < candidateCount) {
            int index = Math.floorMod(cursor++, candidateCount);
            int relativeX = index % diameter - SAMPLE_RADIUS_CHUNKS;
            int relativeZ = index / diameter - SAMPLE_RADIUS_CHUNKS;
            int chunkX = centerChunkX + relativeX;
            int chunkZ = centerChunkZ + relativeZ;
            attempts++;

            long key = chunkKey(chunkX, chunkZ);
            long last = LAST_SAMPLED.getOrDefault(key, Long.MIN_VALUE / 2L);
            if (gameTime - last < RESAMPLE_INTERVAL_TICKS) {
                continue;
            }

            LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
            if (chunk == null) {
                continue;
            }

            GuildMapTileStore.updateChunk(dimensionId, chunkX, chunkZ, sampleChunk(level, chunkX, chunkZ));
            LAST_SAMPLED.put(key, gameTime);
            completed++;
        }
    }

    private static int[] sampleChunk(ClientLevel level, int chunkX, int chunkZ) {
        int[] pixels = new int[256];
        int[] heights = new int[256];
        int[] baseColors = new int[256];
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (int localZ = 0; localZ < 16; localZ++) {
            for (int localX = 0; localX < 16; localX++) {
                int blockX = (chunkX << 4) + localX;
                int blockZ = (chunkZ << 4) + localZ;
                int topY = level.getHeight(Heightmap.Types.WORLD_SURFACE, blockX, blockZ) - 1;
                int startY = Math.max(level.getMinY(), Math.min(level.getMaxY() - 1, topY));
                Sample sample = sampleVisible(level, cursor, blockX, blockZ, startY);
                int index = localZ * 16 + localX;
                heights[index] = sample.height();
                baseColors[index] = sample.color();
            }
        }

        for (int localZ = 0; localZ < 16; localZ++) {
            for (int localX = 0; localX < 16; localX++) {
                int index = localZ * 16 + localX;
                int west = heights[localZ * 16 + Math.max(0, localX - 1)];
                int north = heights[Math.max(0, localZ - 1) * 16 + localX];
                int delta = heights[index] * 2 - west - north;
                int shade = Math.max(-28, Math.min(26, delta * 4));
                pixels[index] = GuildMapColors.shade(baseColors[index], shade);
            }
        }

        return pixels;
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
            Sample sample = new Sample(color, y);
            if (fallback == null) {
                fallback = sample;
            }

            MapColor mapColor = state.getMapColor(level, cursor);
            if (mapColor != MapColor.NONE || !state.getFluidState().isEmpty()) {
                return sample;
            }
        }

        return fallback == null ? new Sample(0xFF17191B, startY) : fallback;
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

    private static long chunkKey(int x, int z) {
        return ((long) x << 32) ^ (z & 0xFFFFFFFFL);
    }

    private record Sample(int color, int height) {
    }
}
