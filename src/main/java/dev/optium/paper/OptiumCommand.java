package dev.optium.paper;

import dev.optium.core.OptimizationEngine;
import dev.optium.core.OptiumConfig;
import dev.optium.core.TuningPlan;

import org.bukkit.Bukkit;
import org.bukkit.GameRule;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.SpawnCategory;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Handles {@code /optium status}, {@code /optium report}, {@code /optium reload}
 * and {@code /optium help}.
 */
final class OptiumCommand implements CommandExecutor, TabCompleter {
    private static final List<String> SUBCOMMANDS = List.of("status", "report", "reload", "help");

    private final OptiumPlugin plugin;

    OptiumCommand(OptiumPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("optium")) {
            return false;
        }
        String sub = args.length == 0 ? "status" : args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "status" -> status(sender);
            case "report" -> report(sender);
            case "reload" -> plugin.reloadOptium(sender);
            case "help" -> help(sender);
            default -> sender.sendMessage("§eUsage: /optium [status|report|reload|help]");
        }
        return true;
    }

    private void status(CommandSender sender) {
        OptiumConfig config = plugin.activeConfig();
        PerformanceMonitor monitor = plugin.monitor();
        DropCleaner cleaner = plugin.dropCleaner();
        OptimizationEngine engine = monitor == null ? null : monitor.engine();
        TuningPlan plan = monitor == null ? null : monitor.currentPlan();
        if (config == null || monitor == null || cleaner == null || engine == null || plan == null) {
            sender.sendMessage("§cOptium settings are not loaded yet.");
            return;
        }
        World world = Bukkit.getWorlds().get(0);
        sender.sendMessage(String.format(Locale.ROOT,
                "§bOptium: view %d/%d (min %d), simulation %d/%d (min %d), random tick %s, spawn radius %s, entity cramming %s.",
                world.getViewDistance(), engine.maximumViewDistance(), engine.minimumViewDistance(),
                world.getSimulationDistance(), engine.maximumSimulationDistance(), engine.minimumSimulationDistance(),
                world.getGameRuleValue(GameRule.RANDOM_TICK_SPEED),
                world.getGameRuleValue(GameRule.SPAWN_RADIUS),
                world.getGameRuleValue(GameRule.MAX_ENTITY_CRAMMING)));
        sender.sendMessage(String.format(Locale.ROOT,
                "§bLimits: monsters %d, animals %d, ambient %d, water %d; pacing monster %d t, animal %d t; items cleaned %d, orbs cleaned %d.",
                world.getMonsterSpawnLimit(), world.getAnimalSpawnLimit(),
                world.getAmbientSpawnLimit(), world.getWaterAnimalSpawnLimit(),
                world.getTicksPerSpawns(SpawnCategory.MONSTER), world.getTicksPerSpawns(SpawnCategory.ANIMAL),
                cleaner.itemsRemoved(), cleaner.orbsRemoved()));
        sender.sendMessage(String.format(Locale.ROOT,
                "§bLoad: average tick %.1f ms, smoothed %.1f ms, reduction steps %d, pacing x%d, TPS %.1f (min %.1f).",
                Bukkit.getAverageTickTime(), monitor.smoothedTickTimeMs(),
                plan.reductionSteps(), plan.pacingMultiplier(), monitor.currentTps(), monitor.minimumTps()));
    }

    private void report(CommandSender sender) {
        OptiumConfig config = plugin.activeConfig();
        PerformanceMonitor monitor = plugin.monitor();
        DropCleaner cleaner = plugin.dropCleaner();
        OptimizationEngine engine = monitor == null ? null : monitor.engine();
        TuningPlan plan = monitor == null ? null : monitor.currentPlan();
        if (config == null || monitor == null || cleaner == null || engine == null || plan == null) {
            sender.sendMessage("§cOptium settings are not loaded yet.");
            return;
        }
        sender.sendMessage("§bOptium report");
        sender.sendMessage(String.format(Locale.ROOT,
                "§7  Samples: %d at %d-tick interval; smoothed tick %.1f ms; peak tick %.1f ms.",
                monitor.samples(), config.sampleIntervalTicks(), monitor.smoothedTickTimeMs(), monitor.peakTickTimeMs()));
        sender.sendMessage(String.format(Locale.ROOT,
                "§7  TPS: current %.1f, minimum %.1f, average %.1f over %d samples.",
                monitor.currentTps(), monitor.minimumTps(), monitor.averageTps(), monitor.tpsHistorySize()));
        sender.sendMessage(String.format(Locale.ROOT,
                "§7  Plan: view %d/%d, simulation %d/%d, reduction steps %d, pacing multiplier x%d, throttled %s.",
                plan.viewDistance(), engine.maximumViewDistance(),
                plan.simulationDistance(), engine.maximumSimulationDistance(),
                plan.reductionSteps(), plan.pacingMultiplier(), plan.isThrottled() ? "yes" : "no"));
        sender.sendMessage(String.format(Locale.ROOT,
                "§7  Cleanup: %d dropped items and %d experience orbs removed while throttled.",
                cleaner.itemsRemoved(), cleaner.orbsRemoved()));
        sender.sendMessage(String.format(Locale.ROOT,
                "§7  Features: view=%s simulation=%s randomTick=%s spawnLimits=%s pacing=%s spawnRadius=%s cramming=%s playerView=%s playerSimulation=%s drops=%s orbs=%s.",
                config.adaptiveViewDistance(), config.adaptiveSimulationDistance(), config.adaptiveRandomTickSpeed(),
                config.adaptiveSpawnLimits(), config.adaptiveSpawnPacing(), config.adaptiveSpawnRadius(),
                config.adaptiveEntityCramming(), config.adaptivePlayerViewDistance(),
                config.adaptivePlayerSimulationDistance(), config.cleanupLaggingItems(),
                config.cleanupLaggingExperienceOrbs()));
    }

    private void help(CommandSender sender) {
        sender.sendMessage("§bOptium commands");
        sender.sendMessage("§7  /optium status §8- current distances, gamerules, limits and load");
        sender.sendMessage("§7  /optium report §8- sampling statistics, TPS history and active features");
        sender.sendMessage("§7  /optium reload §8- reload plugins/Optium/optium.json");
        sender.sendMessage("§7  /optium help §8- this list");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length != 1) {
            return List.of();
        }
        String prefix = args[0].toLowerCase(Locale.ROOT);
        List<String> matches = new ArrayList<>();
        for (String option : SUBCOMMANDS) {
            if (option.startsWith(prefix)) {
                matches.add(option);
            }
        }
        return matches;
    }
}
