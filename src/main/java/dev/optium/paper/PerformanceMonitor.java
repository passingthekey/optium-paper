package dev.optium.paper;

import dev.optium.core.OptimizationEngine;
import dev.optium.core.OptiumConfig;
import dev.optium.core.OptiumCore;
import dev.optium.core.TuningPlan;
import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Owns the sampling loop. Each pass records average tick time and TPS, feeds
 * the tick time into the {@code optium-core} optimization engine and forwards
 * the resulting plan to the plugin. It also keeps a short TPS history so
 * {@code /optium report} can show recent server health.
 */
final class PerformanceMonitor {
    private static final int TPS_HISTORY = 300;

    private final OptiumPlugin plugin;
    private final Deque<Double> tpsHistory = new ArrayDeque<>();
    private OptimizationEngine engine;
    private BukkitTask samplerTask;
    private long samples;
    private double minimumTps = 20.0;
    private double peakTickTimeMs;
    private double lastTps = 20.0;

    PerformanceMonitor(OptiumPlugin plugin) {
        this.plugin = plugin;
    }

    void start(OptiumConfig config) {
        stop();
        engine = OptiumCore.newEngine(config);
        samples = 0;
        minimumTps = 20.0;
        peakTickTimeMs = 0.0;
        lastTps = 20.0;
        tpsHistory.clear();
        int interval = Math.max(20, config.sampleIntervalTicks());
        samplerTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, interval, interval);
    }

    void stop() {
        if (samplerTask != null) {
            samplerTask.cancel();
            samplerTask = null;
        }
    }

    private void tick() {
        OptiumConfig config = plugin.activeConfig();
        OptimizationEngine currentEngine = engine;
        if (config == null || currentEngine == null) {
            return;
        }
        double tickTimeMs = Bukkit.getAverageTickTime();
        lastTps = readTps();
        samples++;
        if (Double.isFinite(tickTimeMs) && tickTimeMs > peakTickTimeMs) {
            peakTickTimeMs = tickTimeMs;
        }
        if (lastTps < minimumTps) {
            minimumTps = lastTps;
        }
        if (!config.adaptiveViewDistance()) {
            return;
        }
        TuningPlan plan = currentEngine.sample(tickTimeMs);
        plugin.onPlan(plan);
    }

    private double readTps() {
        double current = 20.0;
        try {
            double[] tps = Bukkit.getTPS();
            if (tps != null && tps.length > 0 && Double.isFinite(tps[0])) {
                current = Math.min(20.0, tps[0]);
            }
        } catch (RuntimeException ignored) {
        }
        tpsHistory.addLast(current);
        if (tpsHistory.size() > TPS_HISTORY) {
            tpsHistory.removeFirst();
        }
        return current;
    }

    OptimizationEngine engine() {
        return engine;
    }

    TuningPlan currentPlan() {
        return engine == null ? null : engine.currentPlan();
    }

    double smoothedTickTimeMs() {
        return engine == null ? 0.0 : engine.smoothedTickTimeMs();
    }

    long samples() {
        return samples;
    }

    double currentTps() {
        return lastTps;
    }

    double minimumTps() {
        return samples == 0 ? 20.0 : minimumTps;
    }

    double averageTps() {
        if (tpsHistory.isEmpty()) {
            return 20.0;
        }
        double total = 0.0;
        for (double value : tpsHistory) {
            total += value;
        }
        return total / tpsHistory.size();
    }

    double peakTickTimeMs() {
        return peakTickTimeMs;
    }

    int tpsHistorySize() {
        return tpsHistory.size();
    }
}
