package net.zic.guildengine.api.territory.map;

import java.util.Collection;

@FunctionalInterface
public interface TerritoryMapPoiProvider {
    Collection<TerritoryMapPoi> provide(TerritoryMapQuery query);
}
