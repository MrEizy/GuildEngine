package net.zic.guildengine.api.territory.map;

import java.util.Collection;

@FunctionalInterface
public interface TerritoryMapRegionProvider {
    Collection<TerritoryMapRegion> provide(TerritoryMapQuery query);
}
