package net.zic.guildengine.api.territory;

public interface TerritoryIntegrationListener {

    default void onAnchorEstablished(TerritoryAnchorEvent event) {
    }

    default void onAnchorRemoved(TerritoryAnchorEvent event) {
    }

    default void onAnchorUpgraded(TerritoryAnchorEvent event) {
    }

    default void onAnchorRenamed(TerritoryAnchorEvent event) {
    }
}
