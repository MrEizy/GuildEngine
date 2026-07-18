package net.zic.guildengine.client.ui;

import net.minecraft.client.Minecraft;
import net.zic.guildengine.client.ui.map.tile.TerritoryMapTileCache;

public final class TerritoryMapClientSession {

    private static Object connection;

    private TerritoryMapClientSession() {
    }

    public static void ensureCurrent() {
        Object currentConnection = Minecraft.getInstance().getConnection();
        if (connection == currentConnection) {
            return;
        }

        connection = currentConnection;
        TerritoryAtlasTerrainCache.clear();
        TerritoryMapDimensionViewCache.clear();
        TerritoryMapTileCache.clear();
        TerritoryMapRequestScheduler.reset();
    }
}
