package io.github.penguincre8te.create_chronoschunkloader.scheduling;

/** Hysteretic, rate-limited conversion of continuous pressure to whole slots. */
public final class ConcurrencyController {
    private final int min;
    private final int max;
    private final double hysteresis;
    private final int cooldownSamples;
    private int capacity;
    private int cooldown;

    public ConcurrencyController(int min, int max, double hysteresis, int cooldownSamples) {
        if (min < 0 || max < min || !Double.isFinite(hysteresis) || hysteresis < 0 || hysteresis >= 0.5 || cooldownSamples < 0)
            throw new IllegalArgumentException("invalid controller settings");
        this.min = min;
        this.max = max;
        this.hysteresis = hysteresis;
        this.cooldownSamples = cooldownSamples;
        this.capacity = max;
    }

    /** Returns zero while offline, without advancing cooldown or changing retained capacity. */
    public int sample(boolean online, double pressure) {
        if (!online) return 0;
        if (!Double.isFinite(pressure) || pressure < 0 || pressure > 1)
            throw new IllegalArgumentException("pressure must be in [0, 1]");
        if (cooldown > 0) {
            cooldown--;
            return capacity;
        }
        double target = max - (max - min) * pressure;
        if (capacity > min && target < capacity - 0.5 - hysteresis) {
            capacity--;
            cooldown = cooldownSamples;
        } else if (capacity < max && target > capacity + 0.5 + hysteresis) {
            capacity++;
            cooldown = cooldownSamples;
        }
        return capacity;
    }
}
