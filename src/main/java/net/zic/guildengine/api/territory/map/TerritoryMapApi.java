package net.zic.guildengine.api.territory.map;

import net.zic.guildengine.GuildEngine;

import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

public final class TerritoryMapApi {

    private static final int MAX_POIS_PER_VIEW = 256;
    private static final int MAX_REGIONS_PER_VIEW = 128;
    private static final List<TerritoryMapPoiProvider> POI_PROVIDERS = new CopyOnWriteArrayList<>();
    private static final List<TerritoryMapRegionProvider> REGION_PROVIDERS = new CopyOnWriteArrayList<>();

    private TerritoryMapApi() {
    }

    public static void registerPoiProvider(TerritoryMapPoiProvider provider) {
        if (provider != null && !POI_PROVIDERS.contains(provider)) {
            POI_PROVIDERS.add(provider);
        }
    }

    public static void unregisterPoiProvider(TerritoryMapPoiProvider provider) {
        POI_PROVIDERS.remove(provider);
    }

    public static void registerMarkerProvider(TerritoryMapPoiProvider provider) {
        registerPoiProvider(provider);
    }

    public static void unregisterMarkerProvider(TerritoryMapPoiProvider provider) {
        unregisterPoiProvider(provider);
    }

    public static void registerRegionProvider(TerritoryMapRegionProvider provider) {
        if (provider != null && !REGION_PROVIDERS.contains(provider)) {
            REGION_PROVIDERS.add(provider);
        }
    }

    public static void unregisterRegionProvider(TerritoryMapRegionProvider provider) {
        REGION_PROVIDERS.remove(provider);
    }

    public static List<TerritoryMapPoi> collectPois(TerritoryMapQuery query) {
        Map<PoiKey, TerritoryMapPoi> accepted = new LinkedHashMap<>();

        for (TerritoryMapPoiProvider provider : POI_PROVIDERS) {
            Collection<TerritoryMapPoi> supplied;
            try {
                supplied = provider.provide(query);
            } catch (RuntimeException exception) {
                GuildEngine.LOGGER.error("Territory map POI provider failed", exception);
                continue;
            }
            if (supplied == null || supplied.isEmpty()) {
                continue;
            }
            for (TerritoryMapPoi poi : supplied) {
                if (poi == null || !query.dimensionId().equals(poi.dimensionId()) || !query.contains(poi.position())) {
                    continue;
                }
                accepted.putIfAbsent(new PoiKey(poi.typeId(), poi.id()), poi);
                if (accepted.size() >= MAX_POIS_PER_VIEW) {
                    return List.copyOf(accepted.values());
                }
            }
        }
        return List.copyOf(accepted.values());
    }

    public static List<TerritoryMapRegion> collectRegions(TerritoryMapQuery query) {
        Map<RegionKey, TerritoryMapRegion> accepted = new LinkedHashMap<>();
        for (TerritoryMapRegionProvider provider : REGION_PROVIDERS) {
            Collection<TerritoryMapRegion> supplied;
            try {
                supplied = provider.provide(query);
            } catch (RuntimeException exception) {
                GuildEngine.LOGGER.error("Territory map region provider failed", exception);
                continue;
            }
            if (supplied == null || supplied.isEmpty()) {
                continue;
            }
            for (TerritoryMapRegion region : supplied) {
                if (region != null && region.intersects(query)) {
                    accepted.putIfAbsent(new RegionKey(region.typeId(), region.id()), region);
                }
            }
        }
        return accepted.values().stream()
                .sorted(Comparator.comparingInt(TerritoryMapRegion::priority))
                .limit(MAX_REGIONS_PER_VIEW)
                .toList();
    }

    private record PoiKey(String typeId, String id) {
    }

    private record RegionKey(String typeId, String id) {
    }
}
