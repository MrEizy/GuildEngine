package net.zic.guildengine.api.territory;

import java.util.List;


public record TerritoryMapTerrainSample(
        int argbColor,
        int height,
        String surfaceBlockId,
        boolean loaded,
        List<Integer> pixelColors
) {

    public static final int UNLOADED_COLOR = 0xFF16120E;

    public TerritoryMapTerrainSample {
        pixelColors = pixelColors == null ? List.of() : List.copyOf(pixelColors);
    }

    public TerritoryMapTerrainSample(
            int argbColor,
            int height,
            String surfaceBlockId,
            boolean loaded
    ) {
        this(argbColor, height, surfaceBlockId, loaded, List.of());
    }

    public static TerritoryMapTerrainSample unloaded() {
        return new TerritoryMapTerrainSample(UNLOADED_COLOR, 0, "", false, List.of());
    }
}
