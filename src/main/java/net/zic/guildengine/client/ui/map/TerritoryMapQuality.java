package net.zic.guildengine.client.ui.map;

public enum TerritoryMapQuality {
    LIGHTWEIGHT(12, 192, false),
    BALANCED(18, 320, true),
    DETAILED(24, 512, true),
    ULTRA(32, 896, true);

    private final int maximumRadius;
    private final int recommendedTileCapacity;
    private final boolean smoothLod;

    TerritoryMapQuality(int maximumRadius, int recommendedTileCapacity, boolean smoothLod) {
        this.maximumRadius = maximumRadius;
        this.recommendedTileCapacity = recommendedTileCapacity;
        this.smoothLod = smoothLod;
    }

    public int maximumRadius() {
        return maximumRadius;
    }

    public int recommendedTileCapacity() {
        return recommendedTileCapacity;
    }

    public boolean smoothLod() {
        return smoothLod;
    }

    public String translationKey() {
        return "gui.guildengine.territory.map.quality." + name().toLowerCase();
    }

    public TerritoryMapQuality next() {
        TerritoryMapQuality[] values = values();
        return values[(ordinal() + 1) % values.length];
    }
}
