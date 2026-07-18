package net.zic.guildengine.client.ui.map;

public final class TerritoryMapZoom {

    private static final double[] PIXELS_PER_CHUNK = {
            256.0D,
            192.0D,
            144.0D,
            108.0D,
            80.0D,
            60.0D,
            44.0D,
            32.0D,
            24.0D,
            18.0D,
            14.0D,
            10.0D
    };

    private TerritoryMapZoom() {
    }

    public static int minimumLevel() {
        return 0;
    }

    public static int absoluteMaximumLevel() {
        return PIXELS_PER_CHUNK.length - 1;
    }

    public static int clampLevel(int level) {
        return Math.max(minimumLevel(), Math.min(absoluteMaximumLevel(), level));
    }

    public static double pixelsPerChunk(int level) {
        return PIXELS_PER_CHUNK[clampLevel(level)];
    }

    public static int radiusFor(int width, int height, int level, int maximumRadius) {
        double pixels = pixelsPerChunk(level);
        int halfWindow = (int) Math.ceil(Math.max(width, height) / pixels / 2.0D);
        return Math.max(3, Math.min(Math.max(3, maximumRadius), halfWindow + 1));
    }

    public static int maximumLevel(int width, int height, int maximumRadius) {
        int acceptedMaximum = Math.max(3, maximumRadius);
        int result = minimumLevel();
        for (int level = minimumLevel(); level <= absoluteMaximumLevel(); level++) {
            int required = radiusFor(width, height, level, Integer.MAX_VALUE);
            if (required <= acceptedMaximum) {
                result = level;
            }
        }
        return result;
    }

    public static int levelForRadius(int radius) {
        int acceptedRadius = Math.max(3, radius);
        if (acceptedRadius <= 3) return 2;
        if (acceptedRadius <= 4) return 3;
        if (acceptedRadius <= 5) return 4;
        if (acceptedRadius <= 6) return 5;
        if (acceptedRadius <= 8) return 6;
        if (acceptedRadius <= 10) return 7;
        if (acceptedRadius <= 13) return 8;
        if (acceptedRadius <= 17) return 9;
        if (acceptedRadius <= 22) return 10;
        return 11;
    }

    public static int preferredSamples(int level) {
        double pixels = pixelsPerChunk(level);
        if (pixels >= 56.0D) return 16;
        if (pixels >= 28.0D) return 8;
        if (pixels >= 13.0D) return 4;
        return 2;
    }

    public static String translationKey(int level) {
        int accepted = clampLevel(level);
        if (accepted <= 2) return "gui.guildengine.territory.map.zoom.close";
        if (accepted <= 4) return "gui.guildengine.territory.map.zoom.detailed";
        if (accepted <= 7) return "gui.guildengine.territory.map.zoom.local";
        if (accepted <= 9) return "gui.guildengine.territory.map.zoom.regional";
        return "gui.guildengine.territory.map.zoom.world";
    }
}
