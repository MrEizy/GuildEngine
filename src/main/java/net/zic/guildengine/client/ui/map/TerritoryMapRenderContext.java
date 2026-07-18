package net.zic.guildengine.client.ui.map;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.zic.guildengine.client.ui.TerritoryAtlasTerrainCache;
import net.zic.guildengine.client.ui.map.tile.TerritoryMapTileCache;
import net.zic.guildengine.client.ui.map.tile.TerritoryMapTileCell;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class TerritoryMapRenderContext {

    private final OrganizationDashboardPayload payload;
    private final TerritoryMapViewport viewport;
    private final Map<Long, OrganizationDashboardPayload.TerritoryMapChunkView> chunks = new HashMap<>();
    private final Map<String, Integer> territoryColors = new HashMap<>();

    private TerritoryMapMode mode;
    private String selectedAnchorId;
    private boolean showWaypoints;
    private boolean showPois;
    private OrganizationDashboardPayload.TerritoryMapChunkView hoveredChunk;
    private OrganizationDashboardPayload.TerritoryMapChunkView selectedChunk;

    public TerritoryMapRenderContext(
            OrganizationDashboardPayload payload,
            TerritoryMapViewport viewport,
            TerritoryMapMode mode,
            String selectedAnchorId,
            boolean showWaypoints,
            boolean showPois
    ) {
        this.payload = payload;
        this.viewport = viewport;
        this.mode = mode == null ? TerritoryMapMode.POLITICAL : mode;
        this.selectedAnchorId = selectedAnchorId == null ? "" : selectedAnchorId;
        this.showWaypoints = showWaypoints;
        this.showPois = showPois;

        TerritoryMapTileCache.ingest(payload);
        for (OrganizationDashboardPayload.TerritoryMapChunkView chunk : payload.territoryMapChunks()) {
            chunks.put(chunkKey(chunk.chunkX(), chunk.chunkZ()), chunk);
        }
    }

    public OrganizationDashboardPayload payload() {
        return payload;
    }

    public TerritoryMapViewport viewport() {
        return viewport;
    }

    public TerritoryMapMode mode() {
        return mode;
    }

    public void setMode(TerritoryMapMode mode) {
        this.mode = mode == null ? TerritoryMapMode.POLITICAL : mode;
    }

    public String selectedAnchorId() {
        return selectedAnchorId;
    }

    public void setSelectedAnchorId(String selectedAnchorId) {
        this.selectedAnchorId = selectedAnchorId == null ? "" : selectedAnchorId;
    }

    public boolean showWaypoints() {
        return showWaypoints;
    }

    public void setShowWaypoints(boolean showWaypoints) {
        this.showWaypoints = showWaypoints;
    }

    public boolean showPois() {
        return showPois;
    }

    public void setShowPois(boolean showPois) {
        this.showPois = showPois;
    }

    public OrganizationDashboardPayload.TerritoryMapChunkView hoveredChunk() {
        return hoveredChunk;
    }

    public void setHoveredChunk(OrganizationDashboardPayload.TerritoryMapChunkView hoveredChunk) {
        this.hoveredChunk = hoveredChunk;
    }

    public OrganizationDashboardPayload.TerritoryMapChunkView selectedChunk() {
        return selectedChunk;
    }

    public void setSelectedChunk(OrganizationDashboardPayload.TerritoryMapChunkView selectedChunk) {
        this.selectedChunk = selectedChunk;
    }

    public List<OrganizationDashboardPayload.TerritoryMapChunkView> chunks() {
        return payload.territoryMapChunks();
    }

    public List<OrganizationDashboardPayload.TerritoryMapWaypointView> waypoints() {
        return payload.territoryMapWaypoints();
    }

    public List<OrganizationDashboardPayload.TerritoryMapPoiView> pois() {
        return payload.territoryMapPois();
    }

    public OrganizationDashboardPayload.TerritoryMapChunkView chunkAt(int chunkX, int chunkZ) {
        return chunks.get(chunkKey(chunkX, chunkZ));
    }

    public TerritoryMapTileCell tileCell(int chunkX, int chunkZ) {
        return TerritoryMapTileCache.cell(payload.territoryMapDimensionId(), chunkX, chunkZ);
    }

    public TerritoryAtlasTerrainCache.Terrain terrain(OrganizationDashboardPayload.TerritoryMapChunkView chunk) {
        TerritoryMapTileCell cell = tileCell(chunk.chunkX(), chunk.chunkZ());
        if (cell != null && cell.terrain() != null) {
            return cell.terrain();
        }
        return chunk.explored()
                ? TerritoryAtlasTerrainCache.resolve(payload.territoryMapDimensionId(), chunk)
                : null;
    }

    public boolean explored(int chunkX, int chunkZ) {
        TerritoryMapTileCell cell = tileCell(chunkX, chunkZ);
        if (cell != null) {
            return cell.explored();
        }
        OrganizationDashboardPayload.TerritoryMapChunkView chunk = chunkAt(chunkX, chunkZ);
        return chunk != null && chunk.explored();
    }

    public int territoryColor(OrganizationDashboardPayload.TerritoryMapChunkView chunk) {
        String key = chunk.anchorId().isBlank()
                ? chunk.relationshipId() + ':' + chunk.organizationName()
                : chunk.anchorId();
        return territoryColors.computeIfAbsent(key, ignored -> TerritoryMapColors.territoryColor(chunk));
    }

    public void fillClipped(
            GuiGraphicsExtractor graphics,
            int left,
            int top,
            int right,
            int bottom,
            int color
    ) {
        int clippedLeft = Math.max(0, left);
        int clippedTop = Math.max(0, top);
        int clippedRight = Math.min(viewport.width(), right);
        int clippedBottom = Math.min(viewport.height(), bottom);

        if (clippedRight <= clippedLeft || clippedBottom <= clippedTop) {
            return;
        }

        graphics.fill(clippedLeft, clippedTop, clippedRight, clippedBottom, color);
    }

    public static boolean sameTerritoryArea(
            OrganizationDashboardPayload.TerritoryMapChunkView left,
            OrganizationDashboardPayload.TerritoryMapChunkView right
    ) {
        if (right == null || "NONE".equals(right.relationshipId())) {
            return false;
        }
        if (left.anchorId().isBlank() || right.anchorId().isBlank()) {
            return left.organizationName().equals(right.organizationName())
                    && left.relationshipId().equals(right.relationshipId());
        }
        return left.anchorId().equals(right.anchorId());
    }

    private static long chunkKey(int chunkX, int chunkZ) {
        return ((long) chunkX << 32) ^ (chunkZ & 0xFFFFFFFFL);
    }
}
