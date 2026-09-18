package net.zic.guildengine.client.map;

public final class GuildMapCamera {

    public static final double MIN_PIXELS_PER_BLOCK = 0.125D;
    public static final double MAX_PIXELS_PER_BLOCK = 8.0D;
    private static final double ZOOM_STEP = 1.25D;

    private double centerBlockX;
    private double centerBlockZ;
    private double pixelsPerBlock = 1.0D;

    public GuildMapCamera(double centerBlockX, double centerBlockZ) {
        this.centerBlockX = centerBlockX;
        this.centerBlockZ = centerBlockZ;
    }

    public double centerBlockX() {
        return centerBlockX;
    }

    public double centerBlockZ() {
        return centerBlockZ;
    }

    public double pixelsPerBlock() {
        return pixelsPerBlock;
    }

    public void setCenter(double blockX, double blockZ) {
        centerBlockX = blockX;
        centerBlockZ = blockZ;
    }

    public void panPixels(double deltaX, double deltaY) {
        centerBlockX -= deltaX / pixelsPerBlock;
        centerBlockZ -= deltaY / pixelsPerBlock;
    }

    public void zoomAt(double localX, double localY, int viewportWidth, int viewportHeight, double scrollDirection) {
        if (scrollDirection == 0.0D) {
            return;
        }

        double worldX = worldX(localX, viewportWidth);
        double worldZ = worldZ(localY, viewportHeight);
        double multiplier = scrollDirection > 0.0D ? ZOOM_STEP : 1.0D / ZOOM_STEP;
        pixelsPerBlock = clamp(pixelsPerBlock * multiplier, MIN_PIXELS_PER_BLOCK, MAX_PIXELS_PER_BLOCK);
        centerBlockX = worldX - (localX - viewportWidth / 2.0D) / pixelsPerBlock;
        centerBlockZ = worldZ - (localY - viewportHeight / 2.0D) / pixelsPerBlock;
    }

    public double screenX(double worldBlockX, int viewportWidth) {
        return viewportWidth / 2.0D + (worldBlockX - centerBlockX) * pixelsPerBlock;
    }

    public double screenY(double worldBlockZ, int viewportHeight) {
        return viewportHeight / 2.0D + (worldBlockZ - centerBlockZ) * pixelsPerBlock;
    }

    public double worldX(double screenX, int viewportWidth) {
        return centerBlockX + (screenX - viewportWidth / 2.0D) / pixelsPerBlock;
    }

    public double worldZ(double screenY, int viewportHeight) {
        return centerBlockZ + (screenY - viewportHeight / 2.0D) / pixelsPerBlock;
    }

    public int minimumVisibleBlockX(int viewportWidth) {
        return (int) Math.floor(worldX(0.0D, viewportWidth));
    }

    public int maximumVisibleBlockX(int viewportWidth) {
        return (int) Math.ceil(worldX(viewportWidth, viewportWidth));
    }

    public int minimumVisibleBlockZ(int viewportHeight) {
        return (int) Math.floor(worldZ(0.0D, viewportHeight));
    }

    public int maximumVisibleBlockZ(int viewportHeight) {
        return (int) Math.ceil(worldZ(viewportHeight, viewportHeight));
    }

    private static double clamp(double value, double minimum, double maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }
}
