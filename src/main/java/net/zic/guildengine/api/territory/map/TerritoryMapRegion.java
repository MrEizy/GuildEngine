package net.zic.guildengine.api.territory.map;

public record TerritoryMapRegion(
        String id,
        String typeId,
        String dimensionId,
        int minimumChunkX,
        int maximumChunkX,
        int minimumChunkZ,
        int maximumChunkZ,
        String label,
        String detail,
        int fillColor,
        int fillAlpha,
        int borderColor,
        int priority
) {
    public TerritoryMapRegion {
        id = normalized(id, "region", 128);
        typeId = normalized(typeId, "generic", 128);
        dimensionId = normalized(dimensionId, "minecraft:overworld", 128);
        label = normalized(label, "Region", 128);
        detail = normalized(detail, "", 512);
        int minX = Math.min(minimumChunkX, maximumChunkX);
        int maxX = Math.max(minimumChunkX, maximumChunkX);
        int minZ = Math.min(minimumChunkZ, maximumChunkZ);
        int maxZ = Math.max(minimumChunkZ, maximumChunkZ);
        minimumChunkX = minX;
        maximumChunkX = maxX;
        minimumChunkZ = minZ;
        maximumChunkZ = maxZ;
        fillColor = 0xFF000000 | (fillColor & 0x00FFFFFF);
        fillAlpha = Math.max(0, Math.min(160, fillAlpha));
        borderColor = 0xFF000000 | (borderColor & 0x00FFFFFF);
    }

    public boolean intersects(TerritoryMapQuery query) {
        int radius = Math.max(0, query.radius());
        return dimensionId.equals(query.dimensionId())
                && maximumChunkX >= query.centerChunkX() - radius
                && minimumChunkX <= query.centerChunkX() + radius
                && maximumChunkZ >= query.centerChunkZ() - radius
                && minimumChunkZ <= query.centerChunkZ() + radius;
    }

    private static String normalized(String value, String fallback, int maximumLength) {
        String normalized = value == null || value.isBlank() ? fallback : value.strip();
        return normalized.length() <= maximumLength ? normalized : normalized.substring(0, maximumLength);
    }
}
