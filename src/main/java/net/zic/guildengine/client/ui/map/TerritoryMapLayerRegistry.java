package net.zic.guildengine.client.ui.map;

import net.zic.guildengine.client.ui.map.layer.PlayerMapLayer;
import net.zic.guildengine.client.ui.map.layer.TerrainMapLayer;
import net.zic.guildengine.client.ui.map.layer.TerritoryBorderMapLayer;
import net.zic.guildengine.client.ui.map.layer.TerritoryContestedMapLayer;
import net.zic.guildengine.client.ui.map.layer.TerritoryExternalMarkerMapLayer;
import net.zic.guildengine.client.ui.map.layer.TerritoryGridMapLayer;
import net.zic.guildengine.client.ui.map.layer.TerritoryInfluenceHeatMapLayer;
import net.zic.guildengine.client.ui.map.layer.TerritoryMarkerMapLayer;
import net.zic.guildengine.client.ui.map.layer.TerritoryOverlayMapLayer;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class TerritoryMapLayerRegistry {

    private static final List<TerritoryMapLayer> LAYERS = new CopyOnWriteArrayList<>();
    private static volatile List<TerritoryMapLayer> orderedLayers = List.of();

    static {
        register(new TerrainMapLayer());
        register(new TerritoryGridMapLayer());
        register(new TerritoryOverlayMapLayer());
        register(new TerritoryInfluenceHeatMapLayer());
        register(new TerritoryContestedMapLayer());
        register(new TerritoryBorderMapLayer());
        register(new TerritoryExternalMarkerMapLayer());
        register(new TerritoryMarkerMapLayer());
        register(new PlayerMapLayer());
    }

    private TerritoryMapLayerRegistry() {
    }

    public static synchronized void register(TerritoryMapLayer layer) {
        if (layer != null && !LAYERS.contains(layer)) {
            LAYERS.add(layer);
            rebuildOrderedLayers();
        }
    }

    public static synchronized void unregister(TerritoryMapLayer layer) {
        if (LAYERS.remove(layer)) {
            rebuildOrderedLayers();
        }
    }

    public static List<TerritoryMapLayer> layers() {
        return orderedLayers;
    }

    private static void rebuildOrderedLayers() {
        orderedLayers = LAYERS.stream()
                .sorted(Comparator.comparingInt(TerritoryMapLayer::priority))
                .toList();
    }
}
