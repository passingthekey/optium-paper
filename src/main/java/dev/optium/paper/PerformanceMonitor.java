package dev.optium.paper;

import dev.optium.core.OptimizationEngine;
import dev.optium.core.OptiumConfig;
import dev.optium.core.OptiumCore;
import dev.optium.core.TuningPlan;
import dev.optium.metrics.TpsWindow;
import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitTask;

/**
 * Owns the sampling loop. Each pass records average tick time and TPS, feeds
 * the tick time into the optimization engine and forwards the resulting plan
 * to the plugin. It also keeps a rolling TPS window (from {@code optium-metrics})
 * so {@code /optium report} can show recent server health.
 */
final class PerformanceMonitor {
    private static final int TPS_HISTORY = 300;

    private final OptiumPlugin plugin;
    private final TpsWindow tpsWindow = new TpsWindow(TPS_HISTORY);
    private OptimizationEngine engine;
    private BukkitTask samplerTask;
    private long samples;
    private double peakTickTimeMs;

    PerformanceMonitor(OptiumPlugin plugin) {
        this.plugin = plugin;
    }

    void start(OptiumConfig config) {
        stop();
        engine = OptiumCore.newEngine(config);
        samples = 0;
        peakTickTimeMs = 0.0;
        tpsWindow.reset();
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
        tpsWindow.record(readTps());
        samples++;
        if (Double.isFinite(tickTimeMs) && tickTimeMs > peakTickTimeMs) {
            peakTickTimeMs = tickTimeMs;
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
        return tpsWindow.current();
    }

    double minimumTps() {
        return tpsWindow.minimum();
    }

    double averageTps() {
        return tpsWindow.average();
    }

    double peakTickTimeMs() {
        return peakTickTimeMs;
    }

    int tpsHistorySize() {
        return tpsWindow.size();
    }
}
