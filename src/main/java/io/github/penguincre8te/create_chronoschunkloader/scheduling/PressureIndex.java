package io.github.penguincre8te.create_chronoschunkloader.scheduling;

/** Server-independent pressure calculation. The caller controls when samples are taken. */
public final class PressureIndex {
    private final double alpha;
    private double value;
    private boolean initialized;

    public PressureIndex(double alpha) {
        if (!Double.isFinite(alpha) || alpha <= 0 || alpha > 1) {
            throw new IllegalArgumentException("alpha must be in (0, 1]");
        }
        this.alpha = alpha;
    }

    /** Offline observations are ignored and do not change the previous value. */
    public double sample(boolean playersOnline, double rollingMspt, long usedHeap, long maxHeap) {
        if (!playersOnline) return value;
        if (!Double.isFinite(rollingMspt) || rollingMspt < 0 || usedHeap < 0 || maxHeap <= 0) {
            throw new IllegalArgumentException("invalid pressure sample");
        }
        double tickPressure = clamp((rollingMspt - 35.0) / 25.0);
        double heapPressure = clamp(((double) usedHeap / maxHeap - 0.65) / 0.25);
        double sample = Math.max(tickPressure, heapPressure);
        value = initialized ? value + alpha * (sample - value) : sample;
        initialized = true;
        return value;
    }

    public double value() {
        return value;
    }

    private static double clamp(double value) {
        return Math.max(0, Math.min(1, value));
    }
}
