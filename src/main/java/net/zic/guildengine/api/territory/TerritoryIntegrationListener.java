package net.zic.guildengine.api.territory;

public interface TerritoryIntegrationListener {

    public default void onAnchorEstablished(TerritoryAnchorEvent event) {
    }

    public default void onAnchorRemoved(TerritoryAnchorEvent event) {
    }

    public default void onAnchorUpgraded(TerritoryAnchorEvent event) {
    }

    public default void onAnchorRenamed(TerritoryAnchorEvent event) {
    }

    public default void onInfluenceChanged(TerritoryInfluenceChangedEvent event) {
    }
}
