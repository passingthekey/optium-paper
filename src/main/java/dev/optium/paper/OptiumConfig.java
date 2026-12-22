package dev.optium.paper;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Configuration model for Optium. Loaded from and saved to the plugin's JSON config file.
 */
public final class OptiumConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final int MIN_DISTANCE = 2;
    private static final int MAX_DISTANCE = 32;

    private int viewDistance = 10;
    private int simulationDistance = 6;
    private boolean adaptiveViewDistance = true;
    private int minimumViewDistance = 6;
    private double highTickTimeMs = 45.0;
    private double recoveryTickTimeMs = 32.0;
    private int overloadedSamplesToReduce = 2;
    private int healthySamplesToIncrease = 6;
    private int sampleIntervalTicks = 100;
    private int sampleWindowSize = 5;
    private int blockEntityTickInterval = 10;
    private boolean adaptiveSimulationDistance = true;
    private int minimumSimulationDistance = 4;
    private boolean adaptiveRandomTickSpeed = true;
    private int minimumRandomTickSpeed = 1;
    private boolean adaptiveSpawnLimits = true;
    private int spawnLimitStep = 8;
    private int minimumMonsterSpawnLimit = 20;
    private int minimumAnimalSpawnLimit = 5;
    private int minimumAmbientSpawnLimit = 1;
    private int minimumWaterAnimalSpawnLimit = 2;
    private boolean adaptiveSpawnPacing = true;
    private int maximumSpawnPacingMultiplier = 8;
    private boolean adaptiveSpawnRadius = true;
    private int minimumSpawnRadius = 4;
    private boolean adaptiveEntityCramming = true;
    private int entityCrammingStep = 4;
    private int minimumMaxEntityCramming = 8;
    private boolean cleanupLaggingItems = true;
    private boolean cleanupLaggingExperienceOrbs = true;
    private int itemCleanupIntervalSeconds = 120;
    private int itemCleanupMinimumAgeSeconds = 180;
    private boolean adaptivePlayerViewDistance = true;
    private boolean adaptivePlayerSimulationDistance = true;

    public static OptiumConfig load(Path path) throws IOException {
        if (Files.notExists(path)) {
            OptiumConfig defaults = new OptiumConfig();
            Path parent = path.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                GSON.toJson(defaults, writer);
            }
            return defaults;
        }

        final OptiumConfig config;
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            config = GSON.fromJson(reader, OptiumConfig.class);
        } catch (JsonParseException exception) {
            throw new IllegalArgumentException("The config file is not valid JSON.", exception);
        }

        if (config == null) {
            throw new IllegalArgumentException("The config file must contain a JSON object.");
        }
        if (config.blockEntityTickInterval == 0) {
            config.blockEntityTickInterval = 10;
        }
        if (config.sampleWindowSize == 0) {
            config.sampleWindowSize = 5;
        }
        config.validate();
        return config;
    }

    private void validate() {
        if (viewDistance < MIN_DISTANCE || viewDistance > MAX_DISTANCE) {
            throw new IllegalArgumentException("viewDistance must be between 2 and 32.");
        }
        if (simulationDistance < MIN_DISTANCE || simulationDistance > MAX_DISTANCE) {
            throw new IllegalArgumentException("simulationDistance must be between 2 and 32.");
        }
        if (simulationDistance > viewDistance) {
            throw new IllegalArgumentException("simulationDistance cannot exceed viewDistance.");
        }
        if (minimumViewDistance < MIN_DISTANCE || minimumViewDistance > viewDistance) {
            throw new IllegalArgumentException("minimumViewDistance must be between 2 and viewDistance.");
        }
        if (minimumSimulationDistance < MIN_DISTANCE || minimumSimulationDistance > simulationDistance) {
            throw new IllegalArgumentException("minimumSimulationDistance must be between 2 and simulationDistance.");
        }
        if (minimumRandomTickSpeed < 0 || minimumRandomTickSpeed > 100) {
            throw new IllegalArgumentException("minimumRandomTickSpeed must be between 0 and 100.");
        }
        if (!Double.isFinite(highTickTimeMs) || !Double.isFinite(recoveryTickTimeMs)
                || recoveryTickTimeMs < 1 || highTickTimeMs <= recoveryTickTimeMs) {
            throw new IllegalArgumentException("highTickTimeMs must be greater than a positive recoveryTickTimeMs.");
        }
        if (overloadedSamplesToReduce < 1 || overloadedSamplesToReduce > 100) {
            throw new IllegalArgumentException("overloadedSamplesToReduce must be between 1 and 100.");
        }
        if (healthySamplesToIncrease < 1 || healthySamplesToIncrease > 100) {
            throw new IllegalArgumentException("healthySamplesToIncrease must be between 1 and 100.");
        }
        if (sampleIntervalTicks < 20 || sampleIntervalTicks > 1200) {
            throw new IllegalArgumentException("sampleIntervalTicks must be between 20 and 1200.");
        }
        if (sampleWindowSize < 1 || sampleWindowSize > 60) {
            throw new IllegalArgumentException("sampleWindowSize must be between 1 and 60.");
        }
        if (blockEntityTickInterval < 1 || blockEntityTickInterval > 20) {
            throw new IllegalArgumentException("blockEntityTickInterval must be between 1 and 20.");
        }
        if (spawnLimitStep < 0 || spawnLimitStep > 1000) {
            throw new IllegalArgumentException("spawnLimitStep must be between 0 and 1000.");
        }
        validateLimit("minimumMonsterSpawnLimit", minimumMonsterSpawnLimit);
        validateLimit("minimumAnimalSpawnLimit", minimumAnimalSpawnLimit);
        validateLimit("minimumAmbientSpawnLimit", minimumAmbientSpawnLimit);
        validateLimit("minimumWaterAnimalSpawnLimit", minimumWaterAnimalSpawnLimit);
        if (maximumSpawnPacingMultiplier < 1 || maximumSpawnPacingMultiplier > 100) {
            throw new IllegalArgumentException("maximumSpawnPacingMultiplier must be between 1 and 100.");
        }
        if (minimumSpawnRadius < 0 || minimumSpawnRadius > 64) {
            throw new IllegalArgumentException("minimumSpawnRadius must be between 0 and 64.");
        }
        if (entityCrammingStep < 0 || entityCrammingStep > 1000) {
            throw new IllegalArgumentException("entityCrammingStep must be between 0 and 1000.");
        }
        validateLimit("minimumMaxEntityCramming", minimumMaxEntityCramming);
        if (itemCleanupIntervalSeconds < 10 || itemCleanupIntervalSeconds > 3600) {
            throw new IllegalArgumentException("itemCleanupIntervalSeconds must be between 10 and 3600.");
        }
        if (itemCleanupMinimumAgeSeconds < 10 || itemCleanupMinimumAgeSeconds > 3600) {
            throw new IllegalArgumentException("itemCleanupMinimumAgeSeconds must be between 10 and 3600.");
        }
    }

    private static void validateLimit(String name, int value) {
        if (value < 0 || value > 10000) {
            throw new IllegalArgumentException(name + " must be between 0 and 10000.");
        }
    }

    public int viewDistance() {
        return viewDistance;
    }

    public int simulationDistance() {
        return simulationDistance;
    }

    public boolean adaptiveViewDistance() {
        return adaptiveViewDistance;
    }

    public int minimumViewDistance() {
        return minimumViewDistance;
    }

    public double highTickTimeMs() {
        return highTickTimeMs;
    }

    public double recoveryTickTimeMs() {
        return recoveryTickTimeMs;
    }

    public int overloadedSamplesToReduce() {
        return overloadedSamplesToReduce;
    }

    public int healthySamplesToIncrease() {
        return healthySamplesToIncrease;
    }

    public int sampleIntervalTicks() {
        return sampleIntervalTicks;
    }

    public int sampleWindowSize() {
        return sampleWindowSize;
    }

    public int blockEntityTickInterval() {
        return blockEntityTickInterval;
    }

    public boolean adaptiveSimulationDistance() {
        return adaptiveSimulationDistance;
    }

    public int minimumSimulationDistance() {
        return minimumSimulationDistance;
    }

    public boolean adaptiveRandomTickSpeed() {
        return adaptiveRandomTickSpeed;
    }

    public int minimumRandomTickSpeed() {
        return minimumRandomTickSpeed;
    }

    public boolean adaptiveSpawnLimits() {
        return adaptiveSpawnLimits;
    }

    public int spawnLimitStep() {
        return spawnLimitStep;
    }

    public int minimumMonsterSpawnLimit() {
        return minimumMonsterSpawnLimit;
    }

    public int minimumAnimalSpawnLimit() {
        return minimumAnimalSpawnLimit;
    }

    public int minimumAmbientSpawnLimit() {
        return minimumAmbientSpawnLimit;
    }

    public int minimumWaterAnimalSpawnLimit() {
        return minimumWaterAnimalSpawnLimit;
    }

    public boolean adaptiveSpawnPacing() {
        return adaptiveSpawnPacing;
    }

    public int maximumSpawnPacingMultiplier() {
        return maximumSpawnPacingMultiplier;
    }

    public boolean adaptiveSpawnRadius() {
        return adaptiveSpawnRadius;
    }

    public int minimumSpawnRadius() {
        return minimumSpawnRadius;
    }

    public boolean adaptiveEntityCramming() {
        return adaptiveEntityCramming;
    }

    public int entityCrammingStep() {
        return entityCrammingStep;
    }

    public int minimumMaxEntityCramming() {
        return minimumMaxEntityCramming;
    }

    public boolean cleanupLaggingItems() {
        return cleanupLaggingItems;
    }

    public boolean cleanupLaggingExperienceOrbs() {
        return cleanupLaggingExperienceOrbs;
    }

    public int itemCleanupIntervalSeconds() {
        return itemCleanupIntervalSeconds;
    }

    public int itemCleanupMinimumAgeSeconds() {
        return itemCleanupMinimumAgeSeconds;
    }

    public boolean adaptivePlayerViewDistance() {
        return adaptivePlayerViewDistance;
    }

    public boolean adaptivePlayerSimulationDistance() {
        return adaptivePlayerSimulationDistance;
    }
}
