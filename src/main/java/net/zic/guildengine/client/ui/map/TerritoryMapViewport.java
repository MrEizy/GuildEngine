package net.zic.guildengine.client.ui.map;

public final class TerritoryMapViewport {

    private int centerChunkX;
    private int centerChunkZ;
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

    public void setCenter(int centerChunkX, int centerChunkZ) {
        this.centerChunkX = centerChunkX;
        this.centerChunkZ = centerChunkZ;
        this.previewCenterChunkX = centerChunkX;
        this.previewCenterChunkZ = centerChunkZ;
        this.dragOffsetX = 0;
        this.dragOffsetY = 0;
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
        return blockPixelX((double) blockX);
    }

    public int blockPixelY(int blockZ) {
        return blockPixelY((double) blockZ);
    }

    public int blockPixelX(double blockX) {
        double chunkCoordinate = blockX / 16.0D;
        return (int) Math.round(
                gridOffsetX
                        + (chunkCoordinate - previewCenterChunkX + radius) * chunkPixelSize
                        + dragOffsetX
        );
    }

    public int blockPixelY(double blockZ) {
        double chunkCoordinate = blockZ / 16.0D;
        return (int) Math.round(
                gridOffsetY
                        + (chunkCoordinate - previewCenterChunkZ + radius) * chunkPixelSize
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
        return previewCenterChunkX
                - radius
                + (pixelX - gridOffsetX - dragOffsetX) / chunkPixelSize;
    }

    public double chunkCoordinateZAtPixel(double pixelY) {
        return previewCenterChunkZ
                - radius
                + (pixelY - gridOffsetY - dragOffsetY) / chunkPixelSize;
    }

    public int chunkXAtPixel(int pixelX) {
        return (int) Math.floor(chunkCoordinateXAtPixel(pixelX));
    }

    public int chunkZAtPixel(int pixelY) {
        return (int) Math.floor(chunkCoordinateZAtPixel(pixelY));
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
