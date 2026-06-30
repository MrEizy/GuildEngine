package net.zic.guildengine.api.territory;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.zic.guildengine.content.block.custom.OrganizationFlagBlockEntity;
import net.zic.guildengine.features.territory.TerritoryAnchor;
import net.zic.guildengine.features.territory.TerritoryManager;
import net.zic.guildengine.util.GuildEngineProfiler;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;


public final class TerritoryApi {

    public static final int DEFAULT_MAP_SAMPLES_PER_CHUNK = 4;

    private static final int TERRAIN_SAMPLE_CACHE_TTL_TICKS = 120;
    private static final int TERRAIN_SAMPLE_CACHE_MAX_ENTRIES = 8192;

    private static final List<TerritoryIntegrationListener> LISTENERS =
            new CopyOnWriteArrayList<>();

    private static final Map<TerrainSampleKey, CachedTerrainSample> TERRAIN_SAMPLE_CACHE =
            new LinkedHashMap<>(TERRAIN_SAMPLE_CACHE_MAX_ENTRIES, 0.75F, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<TerrainSampleKey, CachedTerrainSample> eldest) {
                    return size() > TERRAIN_SAMPLE_CACHE_MAX_ENTRIES;
                }
            };

    private TerritoryApi() {
    }

    public static Optional<TerritoryAnchor> findAnchor(
            MinecraftServer server,
            UUID anchorId
    ) {
        return TerritoryManager.get(server).findAnchor(anchorId);
    }

    public static Optional<TerritoryAnchor> findAnchorAt(
            ServerLevel level,
            BlockPos position
    ) {
        return TerritoryManager.get(level.getServer()).findAnchorAt(level, position);
    }

    public static List<TerritoryAnchor> findAnchorsFor(
            MinecraftServer server,
            UUID organizationId
    ) {
        return TerritoryManager.get(server).anchorsFor(organizationId);
    }

    public static List<TerritoryAnchor> findInfluencingAnchors(
            ServerLevel level,
            BlockPos position
    ) {
        return TerritoryManager.get(level.getServer()).findInfluencingAnchors(level, position);
    }

    public static Optional<TerritoryAnchor> findPrimaryAnchorAt(
            ServerLevel level,
            BlockPos position
    ) {
        return TerritoryManager.get(level.getServer()).findInfluencingAnchor(level, position);
    }

    public static Optional<TerritoryInfluenceContext> findInfluenceAt(
            ServerLevel level,
            BlockPos position
    ) {
        return TerritoryManager.get(level.getServer())
                .findInfluenceAt(level, position, null);
    }

    public static Optional<TerritoryInfluenceContext> findInfluenceAt(
            ServerPlayer viewer,
            BlockPos position
    ) {
        return TerritoryManager.get(viewer.level().getServer())
                .findInfluenceAt(viewer.level(), position, viewer.getUUID());
    }

    public static Optional<TerritoryInfluenceContext> findInfluenceFor(
            ServerPlayer viewer
    ) {
        return findInfluenceAt(viewer, viewer.blockPosition());
    }

    public static List<TerritoryInfluenceContext> findInfluencesAt(
            ServerLevel level,
            BlockPos position
    ) {
        return TerritoryManager.get(level.getServer())
                .findInfluencesAt(level, position, null);
    }

    public static List<TerritoryInfluenceContext> findInfluencesAt(
            ServerPlayer viewer,
            BlockPos position
    ) {
        return TerritoryManager.get(viewer.level().getServer())
                .findInfluencesAt(viewer.level(), position, viewer.getUUID());
    }

    public static List<TerritoryInfluenceContext> findInfluencesFor(ServerPlayer viewer) {
        return findInfluencesAt(viewer, viewer.blockPosition());
    }

    public static TerritoryManager.InfluenceQuery createInfluenceQuery(
            ServerLevel level,
            UUID viewerPlayerId
    ) {
        return TerritoryManager.get(level.getServer()).createInfluenceQuery(level, viewerPlayerId);
    }

    public static TerritoryManager.PlacementStatus checkStandardPlacement(
            ServerPlayer player,
            ServerLevel level,
            BlockPos position
    ) {
        return TerritoryManager.get(level.getServer()).checkPlacement(player, level, position);
    }

    public static TerritoryManager.PlacementStatus establishOrganizationFlag(
            ServerPlayer player,
            ServerLevel level,
            BlockPos position,
            OrganizationFlagBlockEntity blockEntity
    ) {
        return TerritoryManager.get(level.getServer()).establishAnchor(player, level, position, blockEntity);
    }

    public static TerritoryManager.PlacementStatus establishTaggedStandard(
            ServerPlayer player,
            ServerLevel level,
            BlockPos position,
            String sourceBlockId
    ) {
        return TerritoryManager.get(level.getServer()).establishTaggedStandard(player, level, position, sourceBlockId);
    }

    public static TerritoryManager.UpgradeStatus upgradeAnchor(
            ServerPlayer player,
            UUID anchorId
    ) {
        return TerritoryManager.get(player.level().getServer()).upgradeAnchor(player, anchorId);
    }

    public static TerritoryManager.RenameStatus renameAnchor(
            ServerPlayer player,
            UUID anchorId,
            String requestedName
    ) {
        return TerritoryManager.get(player.level().getServer()).renameAnchor(player, anchorId, requestedName);
    }

    public static Optional<TerritoryAnchor> removeAnchor(
            MinecraftServer server,
            UUID anchorId
    ) {
        return TerritoryManager.get(server).removeAnchor(anchorId);
    }

    public static Optional<TerritoryAnchor> removeAnchorAt(
            ServerLevel level,
            BlockPos position
    ) {
        return TerritoryManager.get(level.getServer()).removeAnchorAt(level, position);
    }

    public static TerritoryMapTerrainSample sampleTerrainForMap(
            ServerLevel level,
            int chunkX,
            int chunkZ
    ) {
        return sampleTerrainForMap(level, chunkX, chunkZ, DEFAULT_MAP_SAMPLES_PER_CHUNK);
    }

    public static TerritoryMapTerrainSample sampleTerrainForMap(
            ServerLevel level,
            int chunkX,
            int chunkZ,
            int samplesPerChunk
    ) {
        return GuildEngineProfiler.measure(
                "atlas_sample",
                () -> sampleTerrainForMapUnprofiled(level, chunkX, chunkZ, samplesPerChunk)
        );
    }

    private static TerritoryMapTerrainSample sampleTerrainForMapUnprofiled(
            ServerLevel level,
            int chunkX,
            int chunkZ,
            int samplesPerChunk
    ) {
        int acceptedSamples = Math.max(1, Math.min(8, samplesPerChunk));
        TerrainSampleKey cacheKey = new TerrainSampleKey(
                TerritoryManager.dimensionId(level),
                chunkX,
                chunkZ,
                acceptedSamples
        );
        long gameTime = level.getGameTime();
        TerritoryMapTerrainSample cached = cachedTerrainSample(cacheKey, gameTime);
        if (cached != null) {
            return cached;
        }

        BlockPos chunkCentre = new BlockPos((chunkX << 4) + 8, level.getSeaLevel(), (chunkZ << 4) + 8);
        if (!level.hasChunkAt(chunkCentre)) {
            TerritoryMapTerrainSample unloaded = TerritoryMapTerrainSample.unloaded();
            cacheTerrainSample(cacheKey, unloaded, gameTime);
            return unloaded;
        }

        int centerX = (chunkX << 4) + 8;
        int centerZ = (chunkZ << 4) + 8;
        TerrainPoint center = sampleTerrainPoint(level, centerX, centerZ);
        List<Integer> colors = new ArrayList<>(acceptedSamples * acceptedSamples);

        for (int zIndex = 0; zIndex < acceptedSamples; zIndex++) {
            for (int xIndex = 0; xIndex < acceptedSamples; xIndex++) {
                int blockX = (chunkX << 4) + Math.min(15, Math.max(0, (xIndex * 16 + 8) / acceptedSamples));
                int blockZ = (chunkZ << 4) + Math.min(15, Math.max(0, (zIndex * 16 + 8) / acceptedSamples));
                TerrainPoint point = sampleTerrainPoint(level, blockX, blockZ);
                colors.add(point.color());
            }
        }

        TerritoryMapTerrainSample sample = new TerritoryMapTerrainSample(
                center.color(),
                center.surfaceY(),
                center.surfaceBlockId(),
                true,
                colors
        );
        cacheTerrainSample(cacheKey, sample, gameTime);
        return sample;
    }

    public static void registerListener(TerritoryIntegrationListener listener) {
        if (listener != null) {
            LISTENERS.add(listener);
        }
    }

    public static void unregisterListener(TerritoryIntegrationListener listener) {
        LISTENERS.remove(listener);
    }

    public static void publishAnchorEstablished(TerritoryAnchor anchor) {
        TerritoryAnchorEvent event = eventFrom(anchor);

        for (TerritoryIntegrationListener listener : LISTENERS) {
            listener.onAnchorEstablished(event);
        }

        publishInfluenceChanged(event);
    }

    public static void publishAnchorRemoved(TerritoryAnchor anchor) {
        TerritoryAnchorEvent event = eventFrom(anchor);

        for (TerritoryIntegrationListener listener : LISTENERS) {
            listener.onAnchorRemoved(event);
        }

        publishInfluenceChanged(event);
    }

    public static void publishAnchorUpgraded(TerritoryAnchor anchor) {
        TerritoryAnchorEvent event = eventFrom(anchor);

        for (TerritoryIntegrationListener listener : LISTENERS) {
            listener.onAnchorUpgraded(event);
        }

        publishInfluenceChanged(event);
    }

    public static void publishAnchorRenamed(TerritoryAnchor anchor) {
        TerritoryAnchorEvent event = eventFrom(anchor);

        for (TerritoryIntegrationListener listener : LISTENERS) {
            listener.onAnchorRenamed(event);
        }

        publishInfluenceChanged(event);
    }

    public static TerritoryAnchorEvent eventFrom(TerritoryAnchor anchor) {
        return new TerritoryAnchorEvent(
                anchor.id(),
                anchor.organizationId(),
                anchor.displayName(),
                anchor.dimensionId(),
                anchor.position(),
                anchor.tierLevel(),
                anchor.radiusChunks(),
                anchor.sourceBlockId()
        );
    }


    private record TerrainPoint(int color, int surfaceY, String surfaceBlockId) {
    }

    private record TerrainSampleKey(String dimensionId, int chunkX, int chunkZ, int samplesPerChunk) {
    }

    private record CachedTerrainSample(TerritoryMapTerrainSample sample, long gameTime) {
    }

    private static TerritoryMapTerrainSample cachedTerrainSample(TerrainSampleKey key, long gameTime) {
        synchronized (TERRAIN_SAMPLE_CACHE) {
            CachedTerrainSample cached = TERRAIN_SAMPLE_CACHE.get(key);
            if (cached == null || gameTime - cached.gameTime() > TERRAIN_SAMPLE_CACHE_TTL_TICKS) {
                return null;
            }
            return cached.sample();
        }
    }

    private static void cacheTerrainSample(TerrainSampleKey key, TerritoryMapTerrainSample sample, long gameTime) {
        synchronized (TERRAIN_SAMPLE_CACHE) {
            TERRAIN_SAMPLE_CACHE.put(key, new CachedTerrainSample(sample, gameTime));
        }
    }

    private static TerrainPoint sampleTerrainPoint(ServerLevel level, int x, int z) {
        int topY = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        int surfaceY = Math.max(level.getMinY(), topY - 1);
        BlockPos surfacePosition = new BlockPos(x, surfaceY, z);
        BlockState state = level.getBlockState(surfacePosition);
        var surfaceBlockKey = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        String surfaceBlockId = surfaceBlockKey == null ? "" : surfaceBlockKey.toString();

        return new TerrainPoint(
                terrainColor(surfaceBlockId, surfaceY, level.getSeaLevel()),
                surfaceY,
                surfaceBlockId
        );
    }

    private static void publishInfluenceChanged(TerritoryAnchorEvent anchor) {
        TerritoryInfluenceChangedEvent event = new TerritoryInfluenceChangedEvent(
                anchor,
                minInfluenceCorner(anchor),
                maxInfluenceCorner(anchor)
        );

        for (TerritoryIntegrationListener listener : LISTENERS) {
            listener.onInfluenceChanged(event);
        }
    }

    private static BlockPos minInfluenceCorner(TerritoryAnchorEvent anchor) {
        return new BlockPos(anchor.minimumBlockX(), anchor.position().getY(), anchor.minimumBlockZ());
    }

    private static BlockPos maxInfluenceCorner(TerritoryAnchorEvent anchor) {
        return new BlockPos(anchor.maximumBlockX(), anchor.position().getY(), anchor.maximumBlockZ());
    }

    private static int terrainColor(String blockId, int surfaceY, int seaLevel) {
        int baseColor = baseTerrainColor(blockId, surfaceY, seaLevel);
        int shade = Math.max(-26, Math.min(30, (surfaceY - seaLevel) / 3));
        return 0xFF000000
                | (shade((baseColor >> 16) & 0xFF, shade) << 16)
                | (shade((baseColor >> 8) & 0xFF, shade) << 8)
                | shade(baseColor & 0xFF, shade);
    }

    private static int baseTerrainColor(String blockId, int surfaceY, int seaLevel) {
        String id = blockId == null ? "" : blockId;

        if (id.contains("water") || surfaceY < seaLevel - 2) return 0x376E9D;
        if (id.contains("lava")) return 0xD66A25;
        if (id.contains("powder_snow") || id.contains("snow") || id.contains("ice")) return 0xDDEAF0;
        if (id.contains("red_sand") || id.contains("red_sandstone")) return 0xB85E32;
        if (id.contains("orange_terracotta")) return 0xA65330;
        if (id.contains("red_terracotta")) return 0x8D3E35;
        if (id.contains("brown_terracotta")) return 0x6F4638;
        if (id.contains("yellow_terracotta")) return 0xB9822F;
        if (id.contains("white_terracotta")) return 0xC89B7C;
        if (id.contains("light_gray_terracotta")) return 0x8D7567;
        if (id.contains("terracotta")) return 0x9B6042;
        if (id.contains("sand") || id.contains("sandstone")) return 0xD6C487;
        if (id.contains("gravel")) return 0x817C72;
        if (id.contains("stone") || id.contains("deepslate") || id.contains("ore")) return 0x737066;
        if (id.contains("coarse_dirt")) return 0x7C5636;
        if (id.contains("rooted_dirt")) return 0x6B4C34;
        if (id.contains("dirt") || id.contains("mud") || id.contains("podzol")) return 0x6A4B30;
        if (id.contains("log") || id.contains("wood") || id.contains("stem")) return 0x755333;
        if (id.contains("dead_bush")) return 0x8A6A3B;
        if (id.contains("leaves") || id.contains("moss") || id.contains("vine")) return 0x326E35;
        if (id.contains("grass") || id.contains("fern") || id.contains("flower")) return 0x4D8B39;
        if (id.contains("netherrack") || id.contains("nylium")) return 0x7B2E30;
        if (id.contains("end_stone")) return 0xD7D19A;

        return 0x4F7F3B;
    }

    private static int shade(int component, int amount) {
        return Math.max(0, Math.min(255, component + amount));
    }
}
