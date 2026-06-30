package net.zic.guildengine.features.territory;

import net.zic.guildengine.config.Config;
import net.zic.guildengine.util.GuildEngineGuardrails;

import java.util.Optional;

public enum TerritoryTier {

    TIER_I(1, "Tier I"),
    TIER_II(2, "Tier II"),
    TIER_III(3, "Tier III"),
    TIER_IV(4, "Tier IV");

    private final int level;
    private final String displayName;

    private TerritoryTier(int level, String displayName) {
        this.level = level;
        this.displayName = displayName;
    }

    public int level() {
        return level;
    }

    public String displayName() {
        return displayName;
    }

    public int radiusChunks() {
        int configuredRadius = switch (this) {
            case TIER_I -> Config.FLAG_TIER_ONE_RADIUS_CHUNKS.get();
            case TIER_II -> Config.FLAG_TIER_TWO_RADIUS_CHUNKS.get();
            case TIER_III -> Config.FLAG_TIER_THREE_RADIUS_CHUNKS.get();
            case TIER_IV -> Config.FLAG_TIER_FOUR_RADIUS_CHUNKS.get();
        };
        return Math.min(configuredRadius, GuildEngineGuardrails.territoryQueryRadiusLimit());
    }

    public int coveredChunkCount() {
        int diameter = radiusChunks() * 2 + 1;
        return diameter * diameter;
    }

    public Optional<TerritoryTier> next() {
        return switch (this) {
            case TIER_I -> Optional.of(TIER_II);
            case TIER_II -> Optional.of(TIER_III);
            case TIER_III -> Optional.of(TIER_IV);
            case TIER_IV -> Optional.empty();
        };
    }

    public boolean isMaximumTier() {
        return next().isEmpty();
    }

    public static TerritoryTier fromLevel(int level) {
        for (TerritoryTier tier : values()) {
            if (tier.level == level) {
                return tier;
            }
        }

        return TIER_I;
    }
}
