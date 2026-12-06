package io.github.penguincre8te.create_chronoschunkloader.scheduling;

/** Gradual capacity controller using measured server tick processing time. */
public final class LoadThrottle {
    private static final double INCREASE_BELOW_MSPT = 35.0;
    private static final double DECREASE_ABOVE_MSPT = 40.0;
    private final int stepTicks;
    private int capacity;
    private int stableTicks;
    private int overloadedTicks;
    private boolean overTarget;

    public LoadThrottle(int stepTicks) {
        if (stepTicks < 1) throw new IllegalArgumentException("invalid step interval");
        this.stepTicks = stepTicks;
    }

    public int sample(boolean online, double mspt, int maximum) {
        if (maximum < 0 || !Double.isFinite(mspt) || mspt < 0)
            throw new IllegalArgumentException("invalid load sample");
        if (!online) {
            stableTicks = overloadedTicks = 0;
            overTarget = false;
            capacity = 0;
            return 0;
        }
        capacity = Math.min(capacity, maximum);
        overTarget = mspt > DECREASE_ABOVE_MSPT;
        if (mspt < INCREASE_BELOW_MSPT) {
            overloadedTicks = 0;
            if (++stableTicks >= stepTicks) {
                capacity = Math.min(maximum, capacity + 1);
                stableTicks = 0;
            }
        } else if (overTarget) {
            stableTicks = 0;
            if (++overloadedTicks >= stepTicks) {
                capacity = Math.max(0, capacity - 1);
                overloadedTicks = 0;
            }
        } else stableTicks = overloadedTicks = 0;
        return capacity;
    }

    public boolean overTarget() { return overTarget; }
}
