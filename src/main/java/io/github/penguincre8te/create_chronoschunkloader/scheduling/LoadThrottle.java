package io.github.penguincre8te.create_chronoschunkloader.scheduling;

/** Server-independent capacity controller for effective tick duration and heap pressure. */
public final class LoadThrottle {
    private static final double EMERGENCY_MSPT = 1000.0 / 15.0;
    private static final double RECOVERY_MSPT = 1000.0 / 19.0;
    private final int stepTicks;
    private int capacity;
    private int stableTicks;
    private int overloadedTicks;
    private boolean emergency;

    public LoadThrottle(int stepTicks) {
        if (stepTicks < 1) throw new IllegalArgumentException("invalid step interval");
        this.stepTicks = stepTicks;
    }

    /** Include the configured tick-rate cap as well as measured processing time. */
    public static double effectiveMspt(double processingMspt, double targetTicksPerSecond) {
        if (!Double.isFinite(processingMspt) || processingMspt < 0
                || !Double.isFinite(targetTicksPerSecond) || targetTicksPerSecond <= 0)
            throw new IllegalArgumentException("invalid tick rate");
        return Math.max(processingMspt, 1000.0 / targetTicksPerSecond);
    }

    public int sample(boolean online, double mspt, double heapRatio, int maximum) {
        if (maximum < 0 || !Double.isFinite(mspt) || mspt < 0 || !Double.isFinite(heapRatio) || heapRatio < 0 || heapRatio > 1)
            throw new IllegalArgumentException("invalid load sample");
        if (!online) {
            stableTicks = overloadedTicks = 0;
            emergency = false;
            capacity = 0;
            return 0;
        }
        capacity = Math.min(capacity, maximum);
        if (mspt > EMERGENCY_MSPT || heapRatio > 0.90) {
            emergency = true;
            stableTicks = overloadedTicks = 0;
            capacity = 0;
            return 0;
        }
        emergency = false;
        if (mspt < RECOVERY_MSPT && heapRatio < 0.80) {
            overloadedTicks = 0;
            if (++stableTicks >= stepTicks) {
                capacity = Math.min(maximum, capacity + 1);
                stableTicks = 0;
            }
        } else {
            stableTicks = 0;
            if (++overloadedTicks >= stepTicks) {
                capacity = Math.max(0, capacity - 1);
                overloadedTicks = 0;
            }
        }
        return capacity;
    }

    public boolean emergency() { return emergency; }
}
