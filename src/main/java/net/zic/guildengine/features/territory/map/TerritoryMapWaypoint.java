package net.zic.guildengine.features.territory.map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;

import java.util.UUID;

public record TerritoryMapWaypoint(
        UUID id,
        UUID ownerId,
        String dimensionId,
        int x,
        int y,
        int z,
        String displayName,
        int color,
        long createdAt
) {
    private static final Codec<UUID> UUID_CODEC = Codec.STRING.xmap(UUID::fromString, UUID::toString);

    public static final Codec<TerritoryMapWaypoint> CODEC =
            RecordCodecBuilder.create(instance -> instance.group(
                    UUID_CODEC.fieldOf("id").forGetter(TerritoryMapWaypoint::id),
                    UUID_CODEC.fieldOf("owner_id").forGetter(TerritoryMapWaypoint::ownerId),
                    Codec.STRING.fieldOf("dimension").forGetter(TerritoryMapWaypoint::dimensionId),
                    Codec.INT.fieldOf("x").forGetter(TerritoryMapWaypoint::x),
                    Codec.INT.fieldOf("y").forGetter(TerritoryMapWaypoint::y),
                    Codec.INT.fieldOf("z").forGetter(TerritoryMapWaypoint::z),
                    Codec.STRING.fieldOf("display_name").forGetter(TerritoryMapWaypoint::displayName),
                    Codec.INT.fieldOf("color").forGetter(TerritoryMapWaypoint::color),
                    Codec.LONG.optionalFieldOf("created_at", 0L).forGetter(TerritoryMapWaypoint::createdAt)
            ).apply(instance, TerritoryMapWaypoint::new));

    public static TerritoryMapWaypoint create(
            UUID ownerId,
            String dimensionId,
            BlockPos position,
            String displayName,
            int color
    ) {
        return new TerritoryMapWaypoint(
                UUID.randomUUID(),
                ownerId,
                dimensionId,
                position.getX(),
                position.getY(),
                position.getZ(),
                displayName,
                0xFF000000 | color,
                System.currentTimeMillis()
        );
    }

    public BlockPos position() {
        return new BlockPos(x, y, z);
    }

    public int chunkX() {
        return x >> 4;
    }

    public int chunkZ() {
        return z >> 4;
    }
}
