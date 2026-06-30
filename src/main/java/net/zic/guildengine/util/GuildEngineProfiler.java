package net.zic.guildengine.util;

import net.zic.guildengine.config.Config;
import net.zic.guildengine.GuildEngine;

import java.util.function.Supplier;


public final class GuildEngineProfiler {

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
            logIfSlow(name, started);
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
            logIfSlow(name, started);
        }
    }

    private static void logIfSlow(String name, long startedNanos) {
        long elapsedNanos = System.nanoTime() - startedNanos;
        double elapsedMillis = elapsedNanos / 1_000_000.0D;
        int thresholdMillis = Math.max(0, Config.PROFILING_THRESHOLD_MS.get());

        if (elapsedMillis >= thresholdMillis) {
            GuildEngine.LOGGER.info(
                    "[GuildEngineProfiler] {} took {} ms",
                    name,
                    String.format(java.util.Locale.ROOT, "%.3f", elapsedMillis)
            );
        }
    }

    private static boolean enabled() {
        try {
            return Config.ENABLE_PROFILING != null && Config.ENABLE_PROFILING.get();
        } catch (IllegalStateException exception) {
            return false;
        }
    }
}
