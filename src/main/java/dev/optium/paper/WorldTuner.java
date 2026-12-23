package dev.optium.paper;

import dev.optium.core.OptiumConfig;
import dev.optium.core.TuningPlan;

import org.bukkit.Bukkit;
import org.bukkit.GameRule;
import org.bukkit.World;
import org.bukkit.entity.SpawnCategory;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Applies {@link TuningPlan}s to every loaded world and remembers the settings
 * each world had before Optium touched them, so a disable or reload restores
 * the server exactly as it was.
 *
 * <p>The numeric policy behind the plan (how many reduction steps, spawn limit
 * steps, pacing multiplier) is computed by {@link TuningPlan}; this class maps
 * those values onto world and gamerule APIs.</p>
 */
final class WorldTuner {
    private static final class WorldDefaults {
        int viewDistance;
        int simulationDistance;
        int randomTickSpeed;
        int spawnRadius;
        int maxEntityCramming;
        int monsterSpawnLimit;
        int animalSpawnLimit;
        int ambientSpawnLimit;
        int waterAnimalSpawnLimit;
        final Map<SpawnCategory, Integer> ticksPerSpawns = new EnumMap<>(SpawnCategory.class);
    }

    private final Map<UUID, WorldDefaults> worlds = new HashMap<>();

    /**
     * Captures world defaults and applies the configured starting distances.
     * Called on enable and after a config reload.
     */
    void applyInitial(OptiumConfig config) {
        for (World world : Bukkit.getWorlds()) {
            WorldDefaults defaults = worlds.computeIfAbsent(world.getUID(), key -> capture(world));
            world.setViewDistance(config.viewDistance());
            world.setSimulationDistance(config.simulationDistance());
            world.setGameRule(GameRule.RANDOM_TICK_SPEED, defaults.randomTickSpeed);
        }
    }

    /**
     * Applies one adaptive sample to every world.
     */
    void apply(TuningPlan plan, OptiumConfig config) {
        for (World world : Bukkit.getWorlds()) {
            WorldDefaults defaults = worlds.computeIfAbsent(world.getUID(), key -> capture(world));
            if (world.getViewDistance() != plan.viewDistance()) {
                world.setViewDistance(plan.viewDistance());
            }
            if (world.getSimulationDistance() != plan.simulationDistance()) {
                world.setSimulationDistance(plan.simulationDistance());
            }
            if (config.adaptiveRandomTickSpeed()) {
                int targetRandomTick = plan.reduce(defaults.randomTickSpeed, config.minimumRandomTickSpeed(), 1);
                Integer currentRandomTick = world.getGameRuleValue(GameRule.RANDOM_TICK_SPEED);
                if (currentRandomTick == null || currentRandomTick != targetRandomTick) {
                    world.setGameRule(GameRule.RANDOM_TICK_SPEED, targetRandomTick);
                }
            }
            if (config.adaptiveSpawnLimits()) {
                int monster = plan.reduce(defaults.monsterSpawnLimit, config.minimumMonsterSpawnLimit(), config.spawnLimitStep());
                if (world.getMonsterSpawnLimit() != monster) {
                    world.setMonsterSpawnLimit(monster);
                }
                int animal = plan.reduce(defaults.animalSpawnLimit, config.minimumAnimalSpawnLimit(), config.spawnLimitStep());
                if (world.getAnimalSpawnLimit() != animal) {
                    world.setAnimalSpawnLimit(animal);
                }
                int ambient = plan.reduce(defaults.ambientSpawnLimit, config.minimumAmbientSpawnLimit(), config.spawnLimitStep());
                if (world.getAmbientSpawnLimit() != ambient) {
                    world.setAmbientSpawnLimit(ambient);
                }
                int water = plan.reduce(defaults.waterAnimalSpawnLimit, config.minimumWaterAnimalSpawnLimit(), config.spawnLimitStep());
                if (world.getWaterAnimalSpawnLimit() != water) {
                    world.setWaterAnimalSpawnLimit(water);
                }
            }
            if (config.adaptiveSpawnPacing()) {
                for (Map.Entry<SpawnCategory, Integer> entry : defaults.ticksPerSpawns.entrySet()) {
                    int targetTicks = plan.scaleTicks(entry.getValue());
                    if (world.getTicksPerSpawns(entry.getKey()) != targetTicks) {
                        world.setTicksPerSpawns(entry.getKey(), targetTicks);
                    }
                }
            }
            if (config.adaptiveSpawnRadius()) {
                int targetRadius = plan.reduce(defaults.spawnRadius, config.minimumSpawnRadius(), 1);
                Integer currentRadius = world.getGameRuleValue(GameRule.SPAWN_RADIUS);
                if (currentRadius == null || currentRadius != targetRadius) {
                    world.setGameRule(GameRule.SPAWN_RADIUS, targetRadius);
                }
            }
            if (config.adaptiveEntityCramming()) {
                int targetCramming = plan.reduce(defaults.maxEntityCramming, config.minimumMaxEntityCramming(),
                        config.entityCrammingStep());
                Integer currentCramming = world.getGameRuleValue(GameRule.MAX_ENTITY_CRAMMING);
                if (currentCramming == null || currentCramming != targetCramming) {
                    world.setGameRule(GameRule.MAX_ENTITY_CRAMMING, targetCramming);
                }
            }
        }
    }

    /**
     * Restores every captured world setting. Called on disable.
     */
    void restoreAll() {
        for (World world : Bukkit.getWorlds()) {
            WorldDefaults defaults = worlds.get(world.getUID());
            if (defaults != null) {
                restore(world, defaults);
            }
        }
        worlds.clear();
    }

    private static WorldDefaults capture(World world) {
        WorldDefaults defaults = new WorldDefaults();
        defaults.viewDistance = world.getViewDistance();
        defaults.simulationDistance = world.getSimulationDistance();
        Integer randomTick = world.getGameRuleValue(GameRule.RANDOM_TICK_SPEED);
        defaults.randomTickSpeed = randomTick == null ? 3 : randomTick;
        Integer spawnRadius = world.getGameRuleValue(GameRule.SPAWN_RADIUS);
        defaults.spawnRadius = spawnRadius == null ? 10 : spawnRadius;
        Integer cramming = world.getGameRuleValue(GameRule.MAX_ENTITY_CRAMMING);
        defaults.maxEntityCramming = cramming == null ? 24 : cramming;
        defaults.monsterSpawnLimit = world.getMonsterSpawnLimit();
        defaults.animalSpawnLimit = world.getAnimalSpawnLimit();
        defaults.ambientSpawnLimit = world.getAmbientSpawnLimit();
        defaults.waterAnimalSpawnLimit = world.getWaterAnimalSpawnLimit();
        for (SpawnCategory category : SpawnCategory.values()) {
            try {
                defaults.ticksPerSpawns.put(category, clampTicks(world.getTicksPerSpawns(category)));
            } catch (IllegalArgumentException ignored) {
                // Category is not backed by this server implementation (e.g. MISC on Paper).
            }
        }
        return defaults;
    }

    private static void restore(World world, WorldDefaults defaults) {
        world.setViewDistance(defaults.viewDistance);
        world.setSimulationDistance(defaults.simulationDistance);
        world.setGameRule(GameRule.RANDOM_TICK_SPEED, defaults.randomTickSpeed);
        world.setGameRule(GameRule.SPAWN_RADIUS, defaults.spawnRadius);
        world.setGameRule(GameRule.MAX_ENTITY_CRAMMING, defaults.maxEntityCramming);
        world.setMonsterSpawnLimit(defaults.monsterSpawnLimit);
        world.setAnimalSpawnLimit(defaults.animalSpawnLimit);
        world.setAmbientSpawnLimit(defaults.ambientSpawnLimit);
        world.setWaterAnimalSpawnLimit(defaults.waterAnimalSpawnLimit);
        for (Map.Entry<SpawnCategory, Integer> entry : defaults.ticksPerSpawns.entrySet()) {
            world.setTicksPerSpawns(entry.getKey(), entry.getValue());
        }
    }

    private static int clampTicks(long value) {
        if (value <= 0) {
            return 1;
        }
        return value > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) value;
    }
}
