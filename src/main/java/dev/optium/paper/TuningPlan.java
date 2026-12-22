package dev.optium.paper;

/**
 * The outcome of one adaptive sample: the distances to use and how many
 * reduction steps the policy is currently backed off by.
 *
 * @param viewDistance        target view distance for the worlds
 * @param simulationDistance  target simulation distance for the worlds
 * @param reductionSteps      number of steps below the configured maximum (0 = healthy)
 * @param pacingMultiplier    multiplier to apply to spawn pacing intervals (1 = healthy)
 */
public record TuningPlan(int viewDistance, int simulationDistance, int reductionSteps, int pacingMultiplier) {

    public TuningPlan {
        if (viewDistance < 1) {
            throw new IllegalArgumentException("viewDistance must be positive");
        }
        if (simulationDistance < 1) {
            throw new IllegalArgumentException("simulationDistance must be positive");
        }
        if (reductionSteps < 0) {
            throw new IllegalArgumentException("reductionSteps must not be negative");
        }
        if (pacingMultiplier < 1) {
            throw new IllegalArgumentException("pacingMultiplier must be at least 1");
        }
    }

    /** True when the policy has backed off at least one step from the maximum settings. */
    public boolean isThrottled() {
        return reductionSteps > 0;
    }

    /**
     * Reduces a configured value (such as a spawn limit or gamerule) by
     * {@code reductionSteps * step}, never going below {@code minimum}.
     * Non-positive originals are returned unchanged because they mean "server default".
     */
    public int reduce(int original, int minimum, int step) {
        if (original <= 0 || reductionSteps <= 0 || step <= 0) {
            return original;
        }
        long target = (long) original - (long) reductionSteps * step;
        if (target < minimum) {
            target = minimum;
        }
        return (int) Math.max(0L, target);
    }

    /**
     * Scales a ticks-per-spawn interval by the current pacing multiplier.
     */
    public int scaleTicks(int originalTicks) {
        long base = Math.max(1, originalTicks);
        long scaled = base * Math.max(1, pacingMultiplier);
        return (int) Math.min(Integer.MAX_VALUE, scaled);
    }
}
