package net.zic.guildengine.api.territory;


public record TerritoryMapTerrainSample(
        int argbColor,
        int height,
        String surfaceBlockId,
        boolean loaded
) {

    public static final int UNLOADED_COLOR = 0xFF16120E;

    public static TerritoryMapTerrainSample unloaded() {
        return new TerritoryMapTerrainSample(UNLOADED_COLOR, 0, "", false);
    }
}
