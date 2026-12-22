package dev.optium.paper;

/**
 * Adaptive view/simulation distance policy driven by server tick time.
 * The policy starts at the configured maximum distances and adjusts them down
 * when tick time stays above the high threshold, then raises them again when
 * tick time stays below the recovery threshold for long enough.
 */
public final class AdaptivePolicy {

    /** Immutable settings applied to a policy instance. */
    public record Settings(
            int maxViewDistance,
            int minViewDistance,
            int maxSimulationDistance,
            int minSimulationDistance,
            int overloadedSamplesToReduce,
            int healthySamplesToIncrease,
            double highTickTimeMs,
            double recoveryTickTimeMs,
            boolean adaptiveSimulationDistance) {
    }

    private final Settings settings;
    private int currentViewDistance;
    private int currentSimulationDistance;
    private int overloadedSamples;
    private int healthySamples;

    public AdaptivePolicy(Settings settings) {
        if (settings == null) {
            throw new IllegalArgumentException("settings");
        }
        this.settings = settings;
        this.currentViewDistance = settings.maxViewDistance();
        this.currentSimulationDistance = settings.maxSimulationDistance();
    }

    public int currentViewDistance() {
        return currentViewDistance;
    }

    public int currentSimulationDistance() {
        return currentSimulationDistance;
    }

    public int maximumViewDistance() {
        return settings.maxViewDistance();
    }

    public int minimumViewDistance() {
        return settings.minViewDistance();
    }

    public int maximumSimulationDistance() {
        return settings.maxSimulationDistance();
    }

    public int minimumSimulationDistance() {
        return settings.minSimulationDistance();
    }

    /**
     * Feeds one tick-time sample into the policy and returns the resulting view distance.
     */
    public int sample(double tickTimeMs) {
        if (!Double.isFinite(tickTimeMs) || tickTimeMs < 0) {
            resetSamples();
            return currentViewDistance;
        }

        if (tickTimeMs >= settings.highTickTimeMs()) {
            healthySamples = 0;
            overloadedSamples++;
            if (overloadedSamples >= settings.overloadedSamplesToReduce()) {
                overloadedSamples = 0;
                currentViewDistance = Math.max(settings.minViewDistance(), currentViewDistance - 1);
                if (settings.adaptiveSimulationDistance()) {
                    int floor = Math.min(settings.minSimulationDistance(), currentViewDistance);
                    currentSimulationDistance = Math.min(currentViewDistance,
                            Math.max(floor, currentSimulationDistance - 1));
                }
            }
        } else if (tickTimeMs <= settings.recoveryTickTimeMs()) {
            overloadedSamples = 0;
            healthySamples++;
            if (healthySamples >= settings.healthySamplesToIncrease()) {
                healthySamples = 0;
                currentViewDistance = Math.min(settings.maxViewDistance(), currentViewDistance + 1);
                if (settings.adaptiveSimulationDistance()) {
                    int ceiling = Math.min(settings.maxSimulationDistance(), currentViewDistance);
                    currentSimulationDistance = Math.min(ceiling, currentSimulationDistance + 1);
                }
            }
        } else {
            resetSamples();
        }

        return currentViewDistance;
    }

    private void resetSamples() {
        overloadedSamples = 0;
        healthySamples = 0;
    }
}
