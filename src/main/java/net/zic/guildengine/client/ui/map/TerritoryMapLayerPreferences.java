package net.zic.guildengine.client.ui.map;

import java.util.EnumSet;
import java.util.Set;

public final class TerritoryMapLayerPreferences {

    private static final EnumSet<TerritoryMapLayerType> ENABLED = EnumSet.noneOf(TerritoryMapLayerType.class);
    private static boolean initialized;

    private TerritoryMapLayerPreferences() {
    }

    public static synchronized Set<TerritoryMapLayerType> initialLayers(
            TerritoryMapMode mode,
            boolean showWaypoints,
            boolean showPois
    ) {
        if (!initialized) {
            applyPresetInternal(mode == null ? TerritoryMapMode.POLITICAL : mode);
            setInternal(TerritoryMapLayerType.WAYPOINTS, showWaypoints);
            setInternal(TerritoryMapLayerType.POIS, showPois);
            initialized = true;
        }
        return EnumSet.copyOf(ENABLED);
    }

    public static synchronized void applyPreset(TerritoryMapMode mode) {
        boolean waypoints = ENABLED.contains(TerritoryMapLayerType.WAYPOINTS);
        boolean pois = ENABLED.contains(TerritoryMapLayerType.POIS);
        boolean fog = ENABLED.contains(TerritoryMapLayerType.FOG);
        applyPresetInternal(mode == null ? TerritoryMapMode.POLITICAL : mode);
        setInternal(TerritoryMapLayerType.WAYPOINTS, waypoints);
        setInternal(TerritoryMapLayerType.POIS, pois);
        setInternal(TerritoryMapLayerType.FOG, fog);
        initialized = true;
    }

    public static synchronized void set(TerritoryMapLayerType layer, boolean enabled) {
        setInternal(layer, enabled);
        initialized = true;
    }

    public static synchronized boolean enabled(TerritoryMapLayerType layer) {
        return ENABLED.contains(layer);
    }

    public static synchronized Set<TerritoryMapLayerType> snapshot() {
        return EnumSet.copyOf(ENABLED);
    }

    private static void applyPresetInternal(TerritoryMapMode mode) {
        ENABLED.clear();
        ENABLED.add(TerritoryMapLayerType.TERRAIN);
        ENABLED.add(TerritoryMapLayerType.FOG);
        ENABLED.add(TerritoryMapLayerType.GRID);
        switch (mode) {
            case TERRAIN -> {
            }
            case POLITICAL -> {
                ENABLED.add(TerritoryMapLayerType.CLAIMS);
                ENABLED.add(TerritoryMapLayerType.BORDERS);
                ENABLED.add(TerritoryMapLayerType.STANDARDS);
                ENABLED.add(TerritoryMapLayerType.CONTESTED);
            }
            case INFLUENCE -> {
                ENABLED.add(TerritoryMapLayerType.INFLUENCE);
                ENABLED.add(TerritoryMapLayerType.BORDERS);
                ENABLED.add(TerritoryMapLayerType.STANDARDS);
                ENABLED.add(TerritoryMapLayerType.CONTESTED);
            }
            case STANDARDS -> {
                ENABLED.add(TerritoryMapLayerType.CLAIMS);
                ENABLED.add(TerritoryMapLayerType.BORDERS);
                ENABLED.add(TerritoryMapLayerType.STANDARDS);
                ENABLED.add(TerritoryMapLayerType.CONTESTED);
            }
            case CUSTOM -> {
                ENABLED.add(TerritoryMapLayerType.CLAIMS);
                ENABLED.add(TerritoryMapLayerType.BORDERS);
                ENABLED.add(TerritoryMapLayerType.STANDARDS);
            }
        }
    }

    private static void setInternal(TerritoryMapLayerType layer, boolean enabled) {
        if (layer == null) {
            return;
        }
        if (enabled) {
            ENABLED.add(layer);
        } else {
            ENABLED.remove(layer);
        }
    }
}
