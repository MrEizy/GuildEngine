package net.zic.guildengine.network.handler;

import net.minecraft.server.level.ServerPlayer;
import net.zic.guildengine.config.Config;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

final class DashboardRequestLimiter {

    private static final Map<RequestKey, Long> LAST_ACCEPTED_AT = new HashMap<>();

    private DashboardRequestLimiter() {
    }

    static boolean allow(ServerPlayer player, RequestKind kind) {
        int cooldownMillis = switch (kind) {
            case TERRITORY_MAP, TERRITORY_WAYPOINT -> Config.TERRITORY_MAP_REFRESH_COOLDOWN_MS.get();
            case OPEN_SCREEN, FULL_REFRESH, PANEL_REFRESH -> Config.DASHBOARD_REFRESH_COOLDOWN_MS.get();
        };

        if (cooldownMillis <= 0) {
            return true;
        }

        long now = System.currentTimeMillis();
        RequestKey key = new RequestKey(player.getUUID(), kind);
        long lastAccepted = LAST_ACCEPTED_AT.getOrDefault(key, 0L);
        if (now - lastAccepted < cooldownMillis) {
            return false;
        }

        LAST_ACCEPTED_AT.put(key, now);
        pruneStaleEntries(now);
        return true;
    }

    private static void pruneStaleEntries(long now) {
        if (LAST_ACCEPTED_AT.size() < 4096) {
            return;
        }

        LAST_ACCEPTED_AT.entrySet().removeIf(entry -> now - entry.getValue() > 60_000L);
    }

    enum RequestKind {
        OPEN_SCREEN,
        FULL_REFRESH,
        PANEL_REFRESH,
        TERRITORY_MAP,
        TERRITORY_WAYPOINT
    }

    private record RequestKey(UUID playerId, RequestKind kind) {
    }
}
