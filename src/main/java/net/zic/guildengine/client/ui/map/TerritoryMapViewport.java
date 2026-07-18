package net.zic.guildengine.client.ui.map;

import net.zic.guildengine.config.ClientConfig;

public final class TerritoryMapViewport {

    private static final long ZOOM_TRANSITION_NANOS = 140_000_000L;

    private int centerChunkX;
    private int centerChunkZ;
    private final int radius;
    private final int width;
    private final int height;

    private int previewCenterChunkX;
    private int previewCenterChunkZ;
    private int dragOffsetX;
    private int dragOffsetY;
    private int zoomLevel;
    private double transitionStartPixels;
    private double transitionTargetPixels;
    private long transitionStartNanos;

    public TerritoryMapViewport(
            int centerChunkX,
            int centerChunkZ,
            int radius,
            int width,
            int height
    ) {
        this(centerChunkX, centerChunkZ, radius, TerritoryMapZoom.levelForRadius(radius), width, height);
    }

    public TerritoryMapViewport(
            int centerChunkX,
            int centerChunkZ,
            int radius,
            int zoomLevel,
            int width,
            int height
    ) {
        this.centerChunkX = centerChunkX;
        this.centerChunkZ = centerChunkZ;
        this.previewCenterChunkX = centerChunkX;
        this.previewCenterChunkZ = centerChunkZ;
        this.radius = Math.max(3, radius);
        this.width = Math.max(1, width);
        this.height = Math.max(1, height);
        this.zoomLevel = TerritoryMapZoom.clampLevel(zoomLevel);
        this.transitionStartPixels = TerritoryMapZoom.pixelsPerChunk(this.zoomLevel);
        this.transitionTargetPixels = this.transitionStartPixels;
    }

    public int centerChunkX() {
        return centerChunkX;
    }

    public int centerChunkZ() {
        return centerChunkZ;
    }

    public int previewCenterChunkX() {
        return previewCenterChunkX;
    }

    public int previewCenterChunkZ() {
        return previewCenterChunkZ;
    }

    public int radius() {
        return radius;
    }

    public int zoomLevel() {
        return zoomLevel;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public double pixelsPerChunk() {
        if (!(ClientConfig.TERRITORY_MAP_SMOOTH_LOD.get()
                && ClientConfig.TERRITORY_MAP_QUALITY.get().smoothLod())
                || transitionStartNanos == 0L) {
            return transitionTargetPixels;
        }
        double progress = Math.min(1.0D, (System.nanoTime() - transitionStartNanos) / (double) ZOOM_TRANSITION_NANOS);
        if (progress >= 1.0D) {
            transitionStartNanos = 0L;
            transitionStartPixels = transitionTargetPixels;
            return transitionTargetPixels;
        }
        double eased = 1.0D - Math.pow(1.0D - progress, 3.0D);
        return transitionStartPixels + (transitionTargetPixels - transitionStartPixels) * eased;
    }

    public int chunkPixelSize() {
        return Math.max(1, (int) Math.round(pixelsPerChunk()));
    }

    public int gridSize() {
        return (int) Math.round(pixelsPerChunk() * (radius * 2 + 1));
    }

    public int gridOffsetX() {
        return (width - gridSize()) / 2;
    }

    public int gridOffsetY() {
        return (height - gridSize()) / 2;
    }

    public int dragOffsetX() {
        return dragOffsetX;
    }

    public int dragOffsetY() {
        return dragOffsetY;
    }

    public void setCenter(int centerChunkX, int centerChunkZ) {
        this.centerChunkX = centerChunkX;
        this.centerChunkZ = centerChunkZ;
        this.previewCenterChunkX = centerChunkX;
        this.previewCenterChunkZ = centerChunkZ;
        this.dragOffsetX = 0;
        this.dragOffsetY = 0;
    }

    public void setZoomLevel(int zoomLevel) {
        int accepted = TerritoryMapZoom.clampLevel(zoomLevel);
        if (accepted == this.zoomLevel) {
            return;
        }
        this.transitionStartPixels = pixelsPerChunk();
        this.zoomLevel = accepted;
        this.transitionTargetPixels = TerritoryMapZoom.pixelsPerChunk(accepted);
        this.transitionStartNanos = System.nanoTime();
    }

    public void setDragOffset(int dragOffsetX, int dragOffsetY) {
        double pixels = Math.max(1.0D, pixelsPerChunk());
        int chunkShiftX = wholeChunkShift(dragOffsetX, pixels);
        int chunkShiftY = wholeChunkShift(dragOffsetY, pixels);

        this.previewCenterChunkX = centerChunkX - chunkShiftX;
        this.previewCenterChunkZ = centerChunkZ - chunkShiftY;
        this.dragOffsetX = (int) Math.round(dragOffsetX - chunkShiftX * pixels);
        this.dragOffsetY = (int) Math.round(dragOffsetY - chunkShiftY * pixels);
    }

    public int chunkLeft(int chunkX) {
        return (int) Math.floor(
                width / 2.0D
                        + (chunkX - previewCenterChunkX - 0.5D) * pixelsPerChunk()
                        + dragOffsetX
        );
    }

    public int chunkTop(int chunkZ) {
        return (int) Math.floor(
                height / 2.0D
                        + (chunkZ - previewCenterChunkZ - 0.5D) * pixelsPerChunk()
                        + dragOffsetY
        );
    }

    public int chunkRight(int chunkX) {
        return (int) Math.ceil(
                width / 2.0D
                        + (chunkX - previewCenterChunkX + 0.5D) * pixelsPerChunk()
                        + dragOffsetX
        );
    }

    public int chunkBottom(int chunkZ) {
        return (int) Math.ceil(
                height / 2.0D
                        + (chunkZ - previewCenterChunkZ + 0.5D) * pixelsPerChunk()
                        + dragOffsetY
        );
    }

    public int chunkCenterX(int chunkX) {
        return (int) Math.round(
                width / 2.0D
                        + (chunkX - previewCenterChunkX) * pixelsPerChunk()
                        + dragOffsetX
        );
    }

    public int chunkCenterY(int chunkZ) {
        return (int) Math.round(
                height / 2.0D
                        + (chunkZ - previewCenterChunkZ) * pixelsPerChunk()
                        + dragOffsetY
        );
    }

    public int blockPixelX(int blockX) {
        return blockPixelX((double) blockX);
    }

    public int blockPixelY(int blockZ) {
        return blockPixelY((double) blockZ);
    }

    public int blockPixelX(double blockX) {
        return (int) Math.round(
                width / 2.0D
                        + (blockX / 16.0D - previewCenterChunkX - 0.5D) * pixelsPerChunk()
                        + dragOffsetX
        );
    }

    public int blockPixelY(double blockZ) {
        return (int) Math.round(
                height / 2.0D
                        + (blockZ / 16.0D - previewCenterChunkZ - 0.5D) * pixelsPerChunk()
                        + dragOffsetY
        );
    }

    public boolean containsPixel(int pixelX, int pixelY, int padding) {
        int acceptedPadding = Math.max(0, padding);
        return pixelX >= acceptedPadding
                && pixelY >= acceptedPadding
                && pixelX < width - acceptedPadding
                && pixelY < height - acceptedPadding;
    }

    public int clampPixelX(int pixelX, int padding) {
        int acceptedPadding = Math.max(0, Math.min(width / 2, padding));
        return Math.max(acceptedPadding, Math.min(width - acceptedPadding - 1, pixelX));
    }

    public int clampPixelY(int pixelY, int padding) {
        int acceptedPadding = Math.max(0, Math.min(height / 2, padding));
        return Math.max(acceptedPadding, Math.min(height - acceptedPadding - 1, pixelY));
    }

    public double chunkCoordinateXAtPixel(double pixelX) {
        return previewCenterChunkX + 0.5D
                + (pixelX - width / 2.0D - dragOffsetX) / pixelsPerChunk();
    }

    public double chunkCoordinateZAtPixel(double pixelY) {
        return previewCenterChunkZ + 0.5D
                + (pixelY - height / 2.0D - dragOffsetY) / pixelsPerChunk();
    }

    public int blockXAtPixel(int pixelX) {
        return (int) Math.floor(chunkCoordinateXAtPixel(pixelX) * 16.0D);
    }

    public int blockZAtPixel(int pixelY) {
        return (int) Math.floor(chunkCoordinateZAtPixel(pixelY) * 16.0D);
    }

    public int chunkXAtPixel(int pixelX) {
        return Math.floorDiv(blockXAtPixel(pixelX), 16);
    }

    public int chunkZAtPixel(int pixelY) {
        return Math.floorDiv(blockZAtPixel(pixelY), 16);
    }

    public int minimumVisibleChunkX() {
        return (int) Math.floor(chunkCoordinateXAtPixel(0.0D)) - 2;
    }

    public int maximumVisibleChunkX() {
        return (int) Math.ceil(chunkCoordinateXAtPixel(width)) + 2;
    }

    public int minimumVisibleChunkZ() {
        return (int) Math.floor(chunkCoordinateZAtPixel(0.0D)) - 2;
    }

    public int maximumVisibleChunkZ() {
        return (int) Math.ceil(chunkCoordinateZAtPixel(height)) + 2;
    }

    public boolean intersects(int left, int top, int right, int bottom) {
        return right > 0 && bottom > 0 && left < width && top < height;
    }

    private static int wholeChunkShift(int offset, double pixelsPerChunk) {
        double magnitude = Math.floor(Math.abs(offset) / pixelsPerChunk);
        return (int) Math.copySign(magnitude, offset);
    }
}
