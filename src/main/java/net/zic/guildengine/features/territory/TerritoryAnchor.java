package net.zic.guildengine.features.territory;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;

import java.util.UUID;


public record TerritoryAnchor(
        UUID id,
        UUID organizationId,
        String dimensionId,
        int x,
        int y,
        int z,
        String displayName,
        int tierLevel,
        UUID placedBy,
        long placedAt,
        String sourceBlockId
) {

    public static final String DEFAULT_DISPLAY_NAME = "Unnamed Standard";
    public static final String BUILT_IN_STANDARD_BLOCK_ID = "guildengine:organization_flag";

    private static final Codec<UUID> UUID_CODEC =
            Codec.STRING.xmap(UUID::fromString, UUID::toString);

    public static final Codec<TerritoryAnchor> CODEC =
            RecordCodecBuilder.create(instance -> instance.group(
                    UUID_CODEC.fieldOf("id").forGetter(TerritoryAnchor::id),
                    UUID_CODEC.fieldOf("organization_id").forGetter(TerritoryAnchor::organizationId),
                    Codec.STRING.fieldOf("dimension").forGetter(TerritoryAnchor::dimensionId),
                    Codec.INT.fieldOf("x").forGetter(TerritoryAnchor::x),
                    Codec.INT.fieldOf("y").forGetter(TerritoryAnchor::y),
                    Codec.INT.fieldOf("z").forGetter(TerritoryAnchor::z),
                    Codec.STRING.optionalFieldOf("display_name", DEFAULT_DISPLAY_NAME)
                            .forGetter(TerritoryAnchor::displayName),
                    Codec.INT.optionalFieldOf("tier", 1).forGetter(TerritoryAnchor::tierLevel),
                    UUID_CODEC.fieldOf("placed_by").forGetter(TerritoryAnchor::placedBy),
                    Codec.LONG.optionalFieldOf("placed_at", 0L).forGetter(TerritoryAnchor::placedAt),
                    Codec.STRING.optionalFieldOf("source_block", BUILT_IN_STANDARD_BLOCK_ID)
                            .forGetter(TerritoryAnchor::sourceBlockId)
            ).apply(instance, TerritoryAnchor::new));

    public static TerritoryAnchor create(
            UUID organizationId,
            String dimensionId,
            BlockPos position,
            UUID placedBy
    ) {
        return create(organizationId, dimensionId, position, placedBy, BUILT_IN_STANDARD_BLOCK_ID);
    }

    public static TerritoryAnchor create(
            UUID organizationId,
            String dimensionId,
            BlockPos position,
            UUID placedBy,
            String sourceBlockId
    ) {
        return new TerritoryAnchor(
                UUID.randomUUID(),
                organizationId,
                dimensionId,
                position.getX(),
                position.getY(),
                position.getZ(),
                DEFAULT_DISPLAY_NAME,
                TerritoryTier.TIER_I.level(),
                placedBy,
                System.currentTimeMillis(),
                sourceBlockId == null || sourceBlockId.isBlank()
                        ? BUILT_IN_STANDARD_BLOCK_ID
                        : sourceBlockId
        );
    }

    public BlockPos position() {
        return new BlockPos(x, y, z);
    }

    public TerritoryAnchor withTier(TerritoryTier newTier) {
        return new TerritoryAnchor(
                id,
                organizationId,
                dimensionId,
                x,
                y,
                z,
                displayName,
                newTier.level(),
                placedBy,
                placedAt,
                sourceBlockId
        );
    }

    public TerritoryAnchor withDisplayName(String newDisplayName) {
        return new TerritoryAnchor(
                id,
                organizationId,
                dimensionId,
                x,
                y,
                z,
                newDisplayName,
                tierLevel,
                placedBy,
                placedAt,
                sourceBlockId
        );
    }

    public boolean usesBuiltInStandard() {
        return BUILT_IN_STANDARD_BLOCK_ID.equals(sourceBlockId);
    }

    public ChunkPos centerChunk() {
        return new ChunkPos(x >> 4, z >> 4);
    }

    public TerritoryTier tier() {
        return TerritoryTier.fromLevel(tierLevel);
    }

    public int radiusChunks() {
        return tier().radiusChunks();
    }

    public int coveredChunkCount() {
        return tier().coveredChunkCount();
    }

    public int minimumChunkX() {
        return centerChunk().x() - radiusChunks();
    }

    public int maximumChunkX() {
        return centerChunk().x() + radiusChunks();
    }

    public int minimumChunkZ() {
        return centerChunk().z() - radiusChunks();
    }

    public int maximumChunkZ() {
        return centerChunk().z() + radiusChunks();
    }

    public int minimumBlockX() {
        return minimumChunkX() << 4;
    }

    public int maximumBlockX() {
        return ((maximumChunkX() + 1) << 4) - 1;
    }

    public int minimumBlockZ() {
        return minimumChunkZ() << 4;
    }

    public int maximumBlockZ() {
        return ((maximumChunkZ() + 1) << 4) - 1;
    }

    public boolean isBuiltInOrganizationFlag() {
        return usesBuiltInStandard();
    }

    public boolean isInDimension(String testedDimensionId) {
        return dimensionId.equals(testedDimensionId);
    }

    public boolean influences(String testedDimensionId, ChunkPos chunk) {
        if (!isInDimension(testedDimensionId)) {
            return false;
        }

        ChunkPos center = centerChunk();
        int radius = radiusChunks();

        return Math.abs(chunk.x() - center.x()) <= radius
                && Math.abs(chunk.z() - center.z()) <= radius;
    }
}
