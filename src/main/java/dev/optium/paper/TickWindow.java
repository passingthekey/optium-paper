package dev.optium.paper;

/**
 * Small ring buffer that smooths tick-time samples so the adaptive policy does
 * not react to single-sample noise.
 */
final class TickWindow {
    private final double[] samples;
    private int next;
    private int count;

    TickWindow(int capacity) {
        this.samples = new double[Math.max(1, capacity)];
    }

    double add(double value) {
        samples[next] = value;
        next = (next + 1) % samples.length;
        if (count < samples.length) {
            count++;
        }
        return average();
    }

    double average() {
        if (count == 0) {
            return 0.0;
        }
        double total = 0.0;
        for (int i = 0; i < count; i++) {
            total += samples[i];
        }
        return total / count;
    }

    void reset() {
        next = 0;
        count = 0;
    }
}
