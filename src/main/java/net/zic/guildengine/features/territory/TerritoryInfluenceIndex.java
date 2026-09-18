package net.zic.guildengine.features.territory;

import net.minecraft.world.level.ChunkPos;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashSet;
import java.util.Set;

public final class TerritoryInfluenceIndex {

    private static final int BUCKET_SIZE_CHUNKS = 16;
    private static final int MAXIMUM_RADIUS_CHUNKS = maximumRadiusChunks();

    private final Map<String, Map<Long, List<TerritoryAnchor>>> anchorsByDimensionAndBucket = new HashMap<>();

    public TerritoryInfluenceIndex(Collection<TerritoryAnchor> anchors) {
        rebuild(anchors);
    }

    public void rebuild(Collection<TerritoryAnchor> anchors) {
        anchorsByDimensionAndBucket.clear();
        for (TerritoryAnchor anchor : anchors) {
            add(anchor);
        }
    }

    public void add(TerritoryAnchor anchor) {
        ChunkPos center = anchor.centerChunk();
        Map<Long, List<TerritoryAnchor>> dimensionIndex = anchorsByDimensionAndBucket.computeIfAbsent(
                anchor.dimensionId(),
                ignored -> new HashMap<>()
        );

        dimensionIndex.computeIfAbsent(
                bucketKey(bucketCoordinate(center.x()), bucketCoordinate(center.z())),
                ignored -> new ArrayList<>()
        ).add(anchor);
    }

    public void update(TerritoryAnchor previous, TerritoryAnchor current) {
        remove(previous);
        add(current);
    }

    public void remove(TerritoryAnchor anchor) {
        Map<Long, List<TerritoryAnchor>> dimensionIndex = anchorsByDimensionAndBucket.get(anchor.dimensionId());
        if (dimensionIndex == null) {
            return;
        }

        ChunkPos center = anchor.centerChunk();
        long key = bucketKey(bucketCoordinate(center.x()), bucketCoordinate(center.z()));
        List<TerritoryAnchor> anchors = dimensionIndex.get(key);
        if (anchors == null) {
            return;
        }

        anchors.removeIf(indexed -> indexed.id().equals(anchor.id()));
        if (anchors.isEmpty()) {
            dimensionIndex.remove(key);
        }
        if (dimensionIndex.isEmpty()) {
            anchorsByDimensionAndBucket.remove(anchor.dimensionId());
        }
    }

    public List<TerritoryAnchor> findInfluencingAnchors(String dimensionId, ChunkPos chunk) {
        Map<Long, List<TerritoryAnchor>> dimensionIndex = anchorsByDimensionAndBucket.get(dimensionId);
        if (dimensionIndex == null) {
            return List.of();
        }

        int minimumBucketX = bucketCoordinate(chunk.x() - MAXIMUM_RADIUS_CHUNKS);
        int maximumBucketX = bucketCoordinate(chunk.x() + MAXIMUM_RADIUS_CHUNKS);
        int minimumBucketZ = bucketCoordinate(chunk.z() - MAXIMUM_RADIUS_CHUNKS);
        int maximumBucketZ = bucketCoordinate(chunk.z() + MAXIMUM_RADIUS_CHUNKS);
        List<TerritoryAnchor> matches = new ArrayList<>();

        for (int bucketX = minimumBucketX; bucketX <= maximumBucketX; bucketX++) {
            for (int bucketZ = minimumBucketZ; bucketZ <= maximumBucketZ; bucketZ++) {
                List<TerritoryAnchor> candidates = dimensionIndex.get(bucketKey(bucketX, bucketZ));
                if (candidates == null) {
                    continue;
                }

                for (TerritoryAnchor candidate : candidates) {
                    if (candidate.influences(dimensionId, chunk)) {
                        matches.add(candidate);
                    }
                }
            }
        }

        return List.copyOf(matches);
    }


    public List<TerritoryAnchor> findIntersectingAnchors(
            String dimensionId,
            int minimumChunkX,
            int maximumChunkX,
            int minimumChunkZ,
            int maximumChunkZ
    ) {
        Map<Long, List<TerritoryAnchor>> dimensionIndex = anchorsByDimensionAndBucket.get(dimensionId);
        if (dimensionIndex == null) {
            return List.of();
        }

        int minimumBucketX = bucketCoordinate(minimumChunkX - MAXIMUM_RADIUS_CHUNKS);
        int maximumBucketX = bucketCoordinate(maximumChunkX + MAXIMUM_RADIUS_CHUNKS);
        int minimumBucketZ = bucketCoordinate(minimumChunkZ - MAXIMUM_RADIUS_CHUNKS);
        int maximumBucketZ = bucketCoordinate(maximumChunkZ + MAXIMUM_RADIUS_CHUNKS);
        Set<TerritoryAnchor> matches = new LinkedHashSet<>();

        for (int bucketX = minimumBucketX; bucketX <= maximumBucketX; bucketX++) {
            for (int bucketZ = minimumBucketZ; bucketZ <= maximumBucketZ; bucketZ++) {
                List<TerritoryAnchor> candidates = dimensionIndex.get(bucketKey(bucketX, bucketZ));
                if (candidates == null) {
                    continue;
                }
                for (TerritoryAnchor candidate : candidates) {
                    if (candidate.maximumChunkX() >= minimumChunkX
                            && candidate.minimumChunkX() <= maximumChunkX
                            && candidate.maximumChunkZ() >= minimumChunkZ
                            && candidate.minimumChunkZ() <= maximumChunkZ) {
                        matches.add(candidate);
                    }
                }
            }
        }

        return List.copyOf(matches);
    }

    private static int maximumRadiusChunks() {
        int maximum = 0;
        for (TerritoryTier tier : TerritoryTier.values()) {
            maximum = Math.max(maximum, tier.radiusChunks());
        }
        return maximum;
    }

    private static int bucketCoordinate(int chunkCoordinate) {
        return Math.floorDiv(chunkCoordinate, BUCKET_SIZE_CHUNKS);
    }

    private static long bucketKey(int x, int z) {
        return (x & 0xffffffffL) | ((z & 0xffffffffL) << 32);
    }
}
