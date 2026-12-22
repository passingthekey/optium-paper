package dev.optium.paper;

/**
 * Public entry point of the Optium core library.
 */
public final class OptiumCore {
    private OptiumCore() {
    }

    /**
     * Creates a new adaptive distance policy from the supplied settings.
     */
    public static AdaptivePolicy newAdaptivePolicy(AdaptivePolicy.Settings settings) {
        return new AdaptivePolicy(settings);
    }

    /**
     * Creates a new optimization engine for the supplied configuration.
     */
    public static OptimizationEngine newEngine(OptiumConfig config) {
        return new OptimizationEngine(config);
    }
}
