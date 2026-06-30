package net.zic.guildengine.util;

import net.zic.guildengine.config.Config;

public final class GuildEngineGuardrails {

    private GuildEngineGuardrails() {
    }

    public static int activityLogRetentionLimit() {
        return Math.max(25, Config.MAX_ACTIVITY_LOG_ENTRIES.get());
    }

    public static int missionRetentionLimit() {
        return Math.max(16, Config.MAX_RETAINED_MISSIONS_PER_ORGANIZATION.get());
    }

    public static int missionDashboardLimit() {
        return Math.max(8, Config.MAX_MISSIONS_SENT_TO_DASHBOARD.get());
    }

    public static int activityDashboardLimit() {
        return Math.max(10, Math.min(Config.MAX_ACTIVITY_LOG_SENT_TO_DASHBOARD.get(), activityLogRetentionLimit()));
    }

    public static int territoryQueryRadiusLimit() {
        return Math.max(0, Config.TERRITORY_QUERY_MAX_RADIUS_CHUNKS.get());
    }

    public static int territoryMapRadiusLimit() {
        int configuredRadius = Math.max(3, Config.TERRITORY_MAP_MAX_RADIUS_CHUNKS.get());
        int chunkLimitedRadius = radiusForChunkBudget(Config.TERRITORY_MAP_MAX_CHUNKS_PER_REQUEST.get());
        return Math.max(3, Math.min(configuredRadius, chunkLimitedRadius));
    }

    public static int clampTerritoryMapRadius(int requestedRadius) {
        return Math.max(3, Math.min(territoryMapRadiusLimit(), requestedRadius));
    }

    public static int territoryMapSamplesPerChunk(int preferredSamples) {
        return Math.max(1, Math.min(Config.TERRITORY_MAP_SAMPLES_PER_CHUNK.get(), preferredSamples));
    }

    private static int radiusForChunkBudget(int maxChunks) {
        int budget = Math.max(49, maxChunks);
        int diameter = (int) Math.floor(Math.sqrt(budget));
        if (diameter % 2 == 0) {
            diameter--;
        }
        return Math.max(3, (diameter - 1) / 2);
    }
}
