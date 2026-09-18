package net.zic.guildengine.client.ui.map;

import net.zic.guildengine.client.map.GuildMapCamera;
import net.zic.guildengine.client.map.GuildMapOverlayState;
import net.zic.guildengine.network.payload.GuildMapOverlayPayload;

public final class GuildMapRenderContext {

    private final GuildMapCamera camera;
    private String dimensionId;
    private int width;
    private int height;
    private boolean showGrid = true;
    private boolean showTerritories = true;
    private boolean showInfluence = true;
    private boolean showStandards = true;
    private boolean showWaypoints = true;
    private boolean showPois = true;
    private boolean showMembers = true;

    public GuildMapRenderContext(GuildMapCamera camera, String dimensionId, int width, int height) {
        this.camera = camera;
        this.dimensionId = dimensionId == null ? "" : dimensionId;
        this.width = width;
        this.height = height;
    }

    public GuildMapCamera camera() {
        return camera;
    }

    public String dimensionId() {
        return dimensionId;
    }

    public void setDimensionId(String dimensionId) {
        this.dimensionId = dimensionId == null ? "" : dimensionId;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public void setSize(int width, int height) {
        this.width = Math.max(1, width);
        this.height = Math.max(1, height);
    }

    public GuildMapOverlayPayload overlay() {
        GuildMapOverlayPayload payload = GuildMapOverlayState.payload();
        return payload != null && dimensionId.equals(payload.dimensionId()) ? payload : null;
    }

    public GuildMapOverlayPayload.ChunkOverlayView chunkAt(int chunkX, int chunkZ) {
        GuildMapOverlayPayload payload = overlay();
        return payload == null ? null : GuildMapOverlayState.chunkAt(chunkX, chunkZ);
    }

    public int blockScreenX(double blockX) {
        return (int) Math.round(camera.screenX(blockX, width));
    }

    public int blockScreenY(double blockZ) {
        return (int) Math.round(camera.screenY(blockZ, height));
    }

    public int chunkLeft(int chunkX) {
        return blockScreenX(chunkX * 16.0D);
    }

    public int chunkTop(int chunkZ) {
        return blockScreenY(chunkZ * 16.0D);
    }

    public int chunkRight(int chunkX) {
        return blockScreenX((chunkX + 1) * 16.0D);
    }

    public int chunkBottom(int chunkZ) {
        return blockScreenY((chunkZ + 1) * 16.0D);
    }

    public boolean showGrid() {
        return showGrid;
    }

    public void setShowGrid(boolean showGrid) {
        this.showGrid = showGrid;
    }

    public boolean showTerritories() {
        return showTerritories;
    }

    public void setShowTerritories(boolean showTerritories) {
        this.showTerritories = showTerritories;
    }

    public boolean showInfluence() {
        return showInfluence;
    }

    public void setShowInfluence(boolean showInfluence) {
        this.showInfluence = showInfluence;
    }

    public boolean showStandards() {
        return showStandards;
    }

    public void setShowStandards(boolean showStandards) {
        this.showStandards = showStandards;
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

    public boolean showMembers() {
        return showMembers;
    }

    public void setShowMembers(boolean showMembers) {
        this.showMembers = showMembers;
    }
}
