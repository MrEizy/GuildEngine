package net.zic.guildengine.client.ui;

import java.util.LinkedHashMap;
import java.util.Map;

public final class TerritoryMapDimensionViewCache {

    private static final int MAX_DIMENSIONS = 32;
    private static final Map<String, Window> WINDOWS = new LinkedHashMap<>(MAX_DIMENSIONS, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Window> eldest) {
            return size() > MAX_DIMENSIONS;
        }
    };

    private TerritoryMapDimensionViewCache() {
    }

    public static void remember(TerritoryMapViewState state) {
        if (state == null || state.dimensionId().isBlank()) {
            return;
        }
        synchronized (WINDOWS) {
            WINDOWS.put(state.dimensionId(), new Window(
                    state.centerChunkX(),
                    state.centerChunkZ(),
                    state.radius(),
                    state.zoomLevel(),
                    state.followingPlayer()
            ));
        }
    }

    public static Window resolve(
            String dimensionId,
            int fallbackCenterChunkX,
            int fallbackCenterChunkZ,
            int fallbackRadius,
            int fallbackZoomLevel,
            boolean fallbackFollowingPlayer
    ) {
        synchronized (WINDOWS) {
            return WINDOWS.getOrDefault(
                    dimensionId,
                    new Window(
                            fallbackCenterChunkX,
                            fallbackCenterChunkZ,
                            fallbackRadius,
                            fallbackZoomLevel,
                            fallbackFollowingPlayer
                    )
            );
        }
    }

    public static void clear() {
        synchronized (WINDOWS) {
            WINDOWS.clear();
        }
    }

    public record Window(
            int centerChunkX,
            int centerChunkZ,
            int radius,
            int zoomLevel,
            boolean followingPlayer
    ) {
    }
}
