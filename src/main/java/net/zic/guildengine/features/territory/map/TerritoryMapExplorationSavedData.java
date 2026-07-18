package net.zic.guildengine.features.territory.map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.zic.guildengine.GuildEngine;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class TerritoryMapExplorationSavedData extends SavedData {

    private static final int REGION_SIZE = 32;
    private static final int WORD_COUNT = REGION_SIZE * REGION_SIZE / Long.SIZE;
    private static final Codec<UUID> UUID_CODEC = Codec.STRING.xmap(UUID::fromString, UUID::toString);

    private static final Codec<SavedRegion> REGION_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUID_CODEC.fieldOf("player_id").forGetter(SavedRegion::playerId),
            Codec.STRING.fieldOf("dimension").forGetter(SavedRegion::dimensionId),
            Codec.INT.fieldOf("region_x").forGetter(SavedRegion::regionX),
            Codec.INT.fieldOf("region_z").forGetter(SavedRegion::regionZ),
            Codec.LONG.listOf().optionalFieldOf("words", List.of()).forGetter(SavedRegion::words)
    ).apply(instance, SavedRegion::new));

    private static final Codec<TerritoryMapExplorationSavedData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            REGION_CODEC.listOf().optionalFieldOf("regions", List.of())
                    .forGetter(TerritoryMapExplorationSavedData::regionsForSaving)
    ).apply(instance, TerritoryMapExplorationSavedData::new));

    public static final SavedDataType<TerritoryMapExplorationSavedData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(GuildEngine.MODID, "territory_map_exploration"),
            TerritoryMapExplorationSavedData::new,
            CODEC
    );

    private final Map<RegionKey, long[]> regions = new LinkedHashMap<>();

    public TerritoryMapExplorationSavedData() {
    }

    private TerritoryMapExplorationSavedData(List<SavedRegion> savedRegions) {
        for (SavedRegion savedRegion : savedRegions) {
            long[] words = new long[WORD_COUNT];
            for (int index = 0; index < Math.min(WORD_COUNT, savedRegion.words().size()); index++) {
                words[index] = savedRegion.words().get(index);
            }
            regions.put(
                    new RegionKey(savedRegion.playerId(), savedRegion.dimensionId(), savedRegion.regionX(), savedRegion.regionZ()),
                    words
            );
        }
    }

    public static TerritoryMapExplorationSavedData get(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    public boolean markExplored(UUID playerId, String dimensionId, int chunkX, int chunkZ) {
        RegionKey key = regionKey(playerId, dimensionId, chunkX, chunkZ);
        long[] words = regions.computeIfAbsent(key, ignored -> new long[WORD_COUNT]);
        int bitIndex = localBitIndex(chunkX, chunkZ);
        int wordIndex = bitIndex / Long.SIZE;
        long mask = 1L << (bitIndex % Long.SIZE);
        if ((words[wordIndex] & mask) != 0L) {
            return false;
        }
        words[wordIndex] |= mask;
        setDirty();
        return true;
    }

    public boolean isExplored(UUID playerId, String dimensionId, int chunkX, int chunkZ) {
        long[] words = regions.get(regionKey(playerId, dimensionId, chunkX, chunkZ));
        if (words == null) {
            return false;
        }
        int bitIndex = localBitIndex(chunkX, chunkZ);
        int wordIndex = bitIndex / Long.SIZE;
        long mask = 1L << (bitIndex % Long.SIZE);
        return (words[wordIndex] & mask) != 0L;
    }

    public Set<String> exploredDimensions(UUID playerId) {
        Set<String> dimensions = new LinkedHashSet<>();
        for (RegionKey key : regions.keySet()) {
            if (key.playerId().equals(playerId)) {
                dimensions.add(key.dimensionId());
            }
        }
        return Collections.unmodifiableSet(dimensions);
    }

    private List<SavedRegion> regionsForSaving() {
        List<SavedRegion> savedRegions = new ArrayList<>(regions.size());
        for (Map.Entry<RegionKey, long[]> entry : regions.entrySet()) {
            RegionKey key = entry.getKey();
            List<Long> words = Arrays.stream(entry.getValue()).boxed().toList();
            savedRegions.add(new SavedRegion(key.playerId(), key.dimensionId(), key.regionX(), key.regionZ(), words));
        }
        return List.copyOf(savedRegions);
    }

    private static RegionKey regionKey(UUID playerId, String dimensionId, int chunkX, int chunkZ) {
        return new RegionKey(
                playerId,
                dimensionId == null ? "" : dimensionId,
                Math.floorDiv(chunkX, REGION_SIZE),
                Math.floorDiv(chunkZ, REGION_SIZE)
        );
    }

    private static int localBitIndex(int chunkX, int chunkZ) {
        int localX = Math.floorMod(chunkX, REGION_SIZE);
        int localZ = Math.floorMod(chunkZ, REGION_SIZE);
        return localZ * REGION_SIZE + localX;
    }

    private record RegionKey(UUID playerId, String dimensionId, int regionX, int regionZ) {
    }

    private record SavedRegion(
            UUID playerId,
            String dimensionId,
            int regionX,
            int regionZ,
            List<Long> words
    ) {
        private SavedRegion {
            dimensionId = dimensionId == null ? "" : dimensionId;
            words = words == null ? List.of() : List.copyOf(words);
        }
    }
}
