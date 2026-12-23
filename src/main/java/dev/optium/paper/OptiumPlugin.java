package dev.optium.paper;

import dev.optium.core.AdaptivePolicy;
import dev.optium.core.OptimizationEngine;
import dev.optium.core.OptiumConfig;
import dev.optium.core.OptiumCore;
import dev.optium.core.TuningPlan;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.nio.file.Path;

/**
 * Optium — adaptive server performance control for Paper.
 *
 * <p>This plugin is the Paper platform adapter. It samples the server's tick
 * time on a schedule ({@link PerformanceMonitor}) and applies the resulting
 * {@link TuningPlan} to worlds and gamerules ({@link WorldTuner}), players
 * ({@link PlayerViewAdapter}) and lagging drops ({@link DropCleaner}).</p>
 *
 * <p>Configuration loading and validation ({@link OptiumConfig}) comes from the
 * {@code optium-config} module, the adaptive policy and tuning maths
 * ({@link AdaptivePolicy}, {@link OptimizationEngine}, {@link TuningPlan}) from
 * {@code optium-policy} and {@code optium-core}, and TPS history tracking from
 * {@code optium-metrics}. Paper resolves those Maven Central coordinates via
 * the {@code libraries:} section of {@code plugin.yml}; none of them are shaded
 * into this jar.</p>
 */
public final class OptiumPlugin extends JavaPlugin {
    private OptiumConfig activeConfig;
    private WorldTuner worldTuner;
    private PlayerViewAdapter playerViewAdapter;
    private DropCleaner dropCleaner;
    private PerformanceMonitor monitor;
    private BukkitTask cleanupTask;
    private volatile TuningPlan currentPlan;

    @Override
    public void onEnable() {
        getDataFolder().mkdirs();
        OptiumCore.init(this);

        worldTuner = new WorldTuner();
        playerViewAdapter = new PlayerViewAdapter(this);
        dropCleaner = new DropCleaner();
        monitor = new PerformanceMonitor(this);
        getServer().getPluginManager().registerEvents(playerViewAdapter, this);

        Path configPath = getDataFolder().toPath().resolve("optium.json");
        try {
            applyConfig(OptiumConfig.load(configPath));
        } catch (Exception exception) {
            getLogger().log(java.util.logging.Level.SEVERE,
                    "Could not load Optium settings from " + configPath + ": " + exception.getMessage(), exception);
        }

        if (getCommand("optium") != null) {
            OptiumCommand command = new OptiumCommand(this);
            getCommand("optium").setExecutor(command);
            getCommand("optium").setTabCompleter(command);
        }
    }

    @Override
    public void onDisable() {
        if (monitor != null) {
            monitor.stop();
        }
        cancelCleanupTask();
        if (worldTuner != null) {
            worldTuner.restoreAll();
        }
        if (playerViewAdapter != null) {
            playerViewAdapter.restoreAll();
        }
    }

    private void applyConfig(OptiumConfig config) {
        activeConfig = config;
        worldTuner.applyInitial(config);
        monitor.start(config);
        currentPlan = monitor.currentPlan();
        if (currentPlan != null) {
            playerViewAdapter.applyAll(config, currentPlan);
        }
        cancelCleanupTask();
        if (config.cleanupLaggingItems() || config.cleanupLaggingExperienceOrbs()) {
            long cleanupTicks = Math.max(200L, config.itemCleanupIntervalSeconds() * 20L);
            cleanupTask = Bukkit.getScheduler().runTaskTimer(this, this::cleanupPass, cleanupTicks, cleanupTicks);
        }
    }

    /**
     * Called by the monitor after each sample. Applies the plan to worlds and
     * players.
     */
    void onPlan(TuningPlan plan) {
        if (plan == null) {
            return;
        }
        currentPlan = plan;
        OptiumConfig config = activeConfig;
        if (config == null) {
            return;
        }
        worldTuner.apply(plan, config);
        playerViewAdapter.applyAll(config, plan);
    }

    private void cleanupPass() {
        OptiumConfig config = activeConfig;
        TuningPlan plan = currentPlan;
        if (config == null || plan == null || !plan.isThrottled()) {
            return;
        }
        dropCleaner.run(config);
    }

    private void cancelCleanupTask() {
        if (cleanupTask != null) {
            cleanupTask.cancel();
            cleanupTask = null;
        }
    }

    void reloadOptium(CommandSender sender) {
        OptiumCore.init(this);
        Path configPath = getDataFolder().toPath().resolve("optium.json");
        try {
            applyConfig(OptiumConfig.load(configPath));
            sender.sendMessage("§aOptium reloaded.");
        } catch (Exception exception) {
            sender.sendMessage("§cOptium could not reload its settings: " + exception.getMessage());
        }
    }

    OptiumConfig activeConfig() {
        return activeConfig;
    }

    PerformanceMonitor monitor() {
        return monitor;
    }

    DropCleaner dropCleaner() {
        return dropCleaner;
    }

    TuningPlan currentPlan() {
        return currentPlan;
    }

    boolean isReady() {
        return activeConfig != null && currentPlan != null;
    }
}
