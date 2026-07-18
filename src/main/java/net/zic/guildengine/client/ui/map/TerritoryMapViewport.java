package net.zic.guildengine.client.ui.map;

public final class TerritoryMapViewport {

    private final int centerChunkX;
    private final int centerChunkZ;
    private final int radius;
    private final int width;
    private final int height;
    private final int chunkPixelSize;
    private final int gridSize;
    private final int gridOffsetX;
    private final int gridOffsetY;

    private int previewCenterChunkX;
    private int previewCenterChunkZ;
    private int dragOffsetX;
    private int dragOffsetY;

    public TerritoryMapViewport(
            int centerChunkX,
            int centerChunkZ,
            int radius,
            int width,
            int height
    ) {
        this.centerChunkX = centerChunkX;
        this.centerChunkZ = centerChunkZ;
        this.previewCenterChunkX = centerChunkX;
        this.previewCenterChunkZ = centerChunkZ;
        this.radius = Math.max(0, radius);
        this.width = Math.max(1, width);
        this.height = Math.max(1, height);

        int diameter = this.radius * 2 + 1;
        this.chunkPixelSize = Math.max(5, Math.min(this.width, this.height) / Math.max(1, diameter));
        this.gridSize = chunkPixelSize * diameter;
        this.gridOffsetX = (this.width - gridSize) / 2;
        this.gridOffsetY = (this.height - gridSize) / 2;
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

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public int chunkPixelSize() {
        return chunkPixelSize;
    }

    public int gridSize() {
        return gridSize;
    }

    public int gridOffsetX() {
        return gridOffsetX;
    }

    public int gridOffsetY() {
        return gridOffsetY;
    }

    public int dragOffsetX() {
        return dragOffsetX;
    }

    public int dragOffsetY() {
        return dragOffsetY;
    }

    public void setDragOffset(int dragOffsetX, int dragOffsetY) {
        int chunkShiftX = dragOffsetX / chunkPixelSize;
        int chunkShiftY = dragOffsetY / chunkPixelSize;

        this.previewCenterChunkX = centerChunkX - chunkShiftX;
        this.previewCenterChunkZ = centerChunkZ - chunkShiftY;
        this.dragOffsetX = dragOffsetX - chunkShiftX * chunkPixelSize;
        this.dragOffsetY = dragOffsetY - chunkShiftY * chunkPixelSize;
    }

    public int chunkLeft(int chunkX) {
        return gridOffsetX
                + (chunkX - previewCenterChunkX + radius) * chunkPixelSize
                + dragOffsetX;
    }

    public int chunkTop(int chunkZ) {
        return gridOffsetY
                + (chunkZ - previewCenterChunkZ + radius) * chunkPixelSize
                + dragOffsetY;
    }

    public int chunkCenterX(int chunkX) {
        return chunkLeft(chunkX) + chunkPixelSize / 2;
    }

    public int chunkCenterY(int chunkZ) {
        return chunkTop(chunkZ) + chunkPixelSize / 2;
    }

    public int blockPixelX(int blockX) {
        int chunkX = Math.floorDiv(blockX, 16);
        int withinChunk = Math.floorMod(blockX, 16);
        return chunkLeft(chunkX) + withinChunk * chunkPixelSize / 16;
    }

    public int blockPixelY(int blockZ) {
        int chunkZ = Math.floorDiv(blockZ, 16);
        int withinChunk = Math.floorMod(blockZ, 16);
        return chunkTop(chunkZ) + withinChunk * chunkPixelSize / 16;
    }

    public int chunkXAtPixel(int pixelX) {
        int gridX = pixelX - gridOffsetX - dragOffsetX;
        return previewCenterChunkX - radius + Math.floorDiv(gridX, chunkPixelSize);
    }

    public int chunkZAtPixel(int pixelY) {
        int gridY = pixelY - gridOffsetY - dragOffsetY;
        return previewCenterChunkZ - radius + Math.floorDiv(gridY, chunkPixelSize);
    }

    public int minimumVisibleChunkX() {
        return previewCenterChunkX - radius - 3;
    }

    public int maximumVisibleChunkX() {
        return previewCenterChunkX + radius + 3;
    }

    public int minimumVisibleChunkZ() {
        return previewCenterChunkZ - radius - 3;
    }

    public int maximumVisibleChunkZ() {
        return previewCenterChunkZ + radius + 3;
    }

    public boolean intersects(int left, int top, int right, int bottom) {
        return right > 0 && bottom > 0 && left < width && top < height;
    }
}
