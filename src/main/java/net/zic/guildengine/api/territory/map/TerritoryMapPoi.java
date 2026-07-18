package net.zic.guildengine.api.territory.map;

import net.minecraft.core.BlockPos;

public record TerritoryMapPoi(
        String id,
        String typeId,
        String dimensionId,
        BlockPos position,
        String label,
        String detail,
        TerritoryMapIcon icon,
        int color
) {
    public TerritoryMapPoi {
        id = normalized(id, "poi", 128);
        typeId = normalized(typeId, "generic", 128);
        dimensionId = normalized(dimensionId, "minecraft:overworld", 128);
        position = position == null ? BlockPos.ZERO : position.immutable();
        label = normalized(label, "Point of Interest", 128);
        detail = normalized(detail, "", 512);
        icon = icon == null ? TerritoryMapIcon.POINT : icon;
        color = 0xFF000000 | color;
    }

    public int chunkX() {
        return position.getX() >> 4;
    }

    public int chunkZ() {
        return position.getZ() >> 4;
    }

    private static String normalized(String value, String fallback, int maximumLength) {
        String normalized = value == null || value.isBlank() ? fallback : value.strip();
        return normalized.length() <= maximumLength
                ? normalized
                : normalized.substring(0, maximumLength);
    }
}
