package net.zic.guildengine.util;

import net.zic.guildengine.GuildEngine;
import net.zic.guildengine.config.Config;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class GuildEngineProfiler {

    private static final Map<String, ProfileStat> STATS = new ConcurrentHashMap<>();

    private GuildEngineProfiler() {
    }

    public static <T> T measure(String name, Supplier<T> supplier) {
        if (!enabled()) {
            return supplier.get();
        }

        long started = System.nanoTime();
        try {
            return supplier.get();
        } finally {
            recordAndLogIfSlow(name, started);
        }
    }

    public static void measure(String name, Runnable runnable) {
        if (!enabled()) {
            runnable.run();
            return;
        }

        long started = System.nanoTime();
        try {
            runnable.run();
        } finally {
            recordAndLogIfSlow(name, started);
        }
    }

    public static List<Snapshot> snapshots() {
        return STATS.entrySet().stream()
                .map(entry -> entry.getValue().snapshot(entry.getKey()))
                .sorted(Comparator.comparingLong(Snapshot::totalNanos).reversed())
                .toList();
    }

    public static void clear() {
        STATS.clear();
    }

    private static void recordAndLogIfSlow(String name, long startedNanos) {
        long elapsedNanos = System.nanoTime() - startedNanos;
        STATS.computeIfAbsent(safeName(name), ignored -> new ProfileStat()).record(elapsedNanos);

        double elapsedMillis = elapsedNanos / 1_000_000.0D;
        int thresholdMillis = Math.max(0, Config.PROFILING_THRESHOLD_MS.get());

        if (elapsedMillis >= thresholdMillis) {
            GuildEngine.LOGGER.info(
                    "[GuildEngineProfiler] {} took {} ms",
                    safeName(name),
                    String.format(java.util.Locale.ROOT, "%.3f", elapsedMillis)
            );
        }
    }

    private static String safeName(String name) {
        return name == null || name.isBlank() ? "unnamed" : name.strip();
    }

    private static boolean enabled() {
        try {
            return Config.ENABLE_PROFILING != null && Config.ENABLE_PROFILING.get();
        } catch (IllegalStateException exception) {
            return false;
        }
    }

    public record Snapshot(String name, long calls, long totalNanos, long maxNanos) {
        public long averageNanos() {
            return calls <= 0L ? 0L : totalNanos / calls;
        }
    }

    private static final class ProfileStat {
        private long calls;
        private long totalNanos;
        private long maxNanos;

        private synchronized void record(long elapsedNanos) {
            calls++;
            totalNanos += Math.max(0L, elapsedNanos);
            maxNanos = Math.max(maxNanos, elapsedNanos);
        }

        private synchronized Snapshot snapshot(String name) {
            return new Snapshot(name, calls, totalNanos, maxNanos);
        }
    }
}
