package dev.optium.paper;

import java.util.Objects;

/**
 * The adaptive optimization engine: smooths tick-time samples, runs the
 * {@link AdaptivePolicy} state machine and produces a {@link TuningPlan} that
 * a platform adapter applies to its worlds.
 */
public final class OptimizationEngine {
    private final OptiumConfig config;
    private final AdaptivePolicy policy;
    private final TickWindow window;
    private volatile TuningPlan currentPlan;
    private volatile double smoothedTickTimeMs;

    public OptimizationEngine(OptiumConfig config) {
        this.config = Objects.requireNonNull(config, "config");
        this.policy = new AdaptivePolicy(new AdaptivePolicy.Settings(
                config.viewDistance(),
                config.minimumViewDistance(),
                config.simulationDistance(),
                config.minimumSimulationDistance(),
                config.overloadedSamplesToReduce(),
                config.healthySamplesToIncrease(),
                config.highTickTimeMs(),
                config.recoveryTickTimeMs(),
                config.adaptiveSimulationDistance()));
        this.window = new TickWindow(config.sampleWindowSize());
        this.currentPlan = planFor(policy.currentViewDistance(), policy.currentSimulationDistance());
    }

    /**
     * Feeds one raw average-tick-time sample (milliseconds) into the engine and
     * returns the resulting tuning plan.
     */
    public TuningPlan sample(double rawTickTimeMs) {
        if (!Double.isFinite(rawTickTimeMs) || rawTickTimeMs < 0) {
            window.reset();
            return currentPlan;
        }
        double smoothed = window.add(rawTickTimeMs);
        smoothedTickTimeMs = smoothed;
        int viewDistance = policy.sample(smoothed);
        currentPlan = planFor(viewDistance, policy.currentSimulationDistance());
        return currentPlan;
    }

    private TuningPlan planFor(int viewDistance, int simulationDistance) {
        int reductions = Math.max(0, policy.maximumViewDistance() - viewDistance);
        int multiplier = reductions > 0
                ? Math.min(config.maximumSpawnPacingMultiplier(), 1 + reductions)
                : 1;
        return new TuningPlan(viewDistance, simulationDistance, reductions, multiplier);
    }

    public OptiumConfig config() {
        return config;
    }

    public TuningPlan currentPlan() {
        return currentPlan;
    }

    public double smoothedTickTimeMs() {
        return smoothedTickTimeMs;
    }

    public int currentViewDistance() {
        return policy.currentViewDistance();
    }

    public int currentSimulationDistance() {
        return policy.currentSimulationDistance();
    }

    public int maximumViewDistance() {
        return policy.maximumViewDistance();
    }

    public int minimumViewDistance() {
        return policy.minimumViewDistance();
    }

    public int maximumSimulationDistance() {
        return policy.maximumSimulationDistance();
    }

    public int minimumSimulationDistance() {
        return policy.minimumSimulationDistance();
    }
}
