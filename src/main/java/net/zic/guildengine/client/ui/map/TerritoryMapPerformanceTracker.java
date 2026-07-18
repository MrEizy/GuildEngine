package net.zic.guildengine.client.ui.map;

import net.zic.guildengine.GuildEngine;
import net.zic.guildengine.config.ClientConfig;

import java.util.LinkedHashMap;
import java.util.Map;

public final class TerritoryMapPerformanceTracker {

    private static final Map<String, Long> LAYER_TOTALS = new LinkedHashMap<>();
    private static long frameCount;
    private static long totalFrameNanos;
    private static long lastFrameNanos;
    private static long worstFrameNanos;
    private static long lastLogNanos;

    private TerritoryMapPerformanceTracker() {
    }

    public static synchronized void recordFrame(long frameNanos, Map<String, Long> layerNanos) {
        long accepted = Math.max(0L, frameNanos);
        frameCount++;
        totalFrameNanos += accepted;
        lastFrameNanos = accepted;
        worstFrameNanos = Math.max(worstFrameNanos, accepted);
        for (Map.Entry<String, Long> entry : layerNanos.entrySet()) {
            LAYER_TOTALS.merge(entry.getKey(), Math.max(0L, entry.getValue()), Long::sum);
        }
        maybeLog();
    }

    public static synchronized Snapshot snapshot() {
        double average = frameCount == 0L ? 0.0D : totalFrameNanos / 1_000_000.0D / frameCount;
        return new Snapshot(
                frameCount,
                lastFrameNanos / 1_000_000.0D,
                average,
                worstFrameNanos / 1_000_000.0D
        );
    }

    private static void maybeLog() {
        if (!ClientConfig.TERRITORY_MAP_PROFILE_RENDERING.get()) {
            return;
        }
        long now = System.nanoTime();
        long interval = ClientConfig.TERRITORY_MAP_PROFILE_INTERVAL_SECONDS.get() * 1_000_000_000L;
        if (now - lastLogNanos < interval) {
            return;
        }
        lastLogNanos = now;
        Snapshot snapshot = snapshot();
        GuildEngine.LOGGER.info(
                "Guild atlas rendering: last={}ms average={}ms worst={}ms frames={} layers={}",
                round(snapshot.lastMilliseconds()),
                round(snapshot.averageMilliseconds()),
                round(snapshot.worstMilliseconds()),
                snapshot.frames(),
                layerSummary()
        );
    }

    private static String layerSummary() {
        if (frameCount == 0L || LAYER_TOTALS.isEmpty()) {
            return "none";
        }
        StringBuilder builder = new StringBuilder();
        for (Map.Entry<String, Long> entry : LAYER_TOTALS.entrySet()) {
            if (!builder.isEmpty()) {
                builder.append(", ");
            }
            builder.append(entry.getKey())
                    .append('=')
                    .append(round(entry.getValue() / 1_000_000.0D / frameCount))
                    .append("ms");
        }
        return builder.toString();
    }

    private static double round(double value) {
        return Math.round(value * 100.0D) / 100.0D;
    }

    public record Snapshot(
            long frames,
            double lastMilliseconds,
            double averageMilliseconds,
            double worstMilliseconds
    ) {
    }
}
