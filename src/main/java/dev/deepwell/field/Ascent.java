package dev.deepwell.field;

/**
 * Tracks net ascent, not the sum of every positive motion sample. A short jump
 * onto the same block cannot be repeated to create artificial strain.
 */
public final class Ascent {
    private static final double EPS = 1.0e-5;
    // A pearl, command or mod can reposition the player inside this same world.
    // A large discontinuity is not a ladder or flight sample.
    private static final double MAX_TICK_TRAVEL = 3.0;
    private static final double DROP_RESET = 1.75;
    private final double grace, threshold;
    private final int restTicks;
    private double last = Double.NaN;
    private double foot, high, strain;
    private int resting, risingTicks;

    public Ascent(double grace, double threshold, int restTicks) {
        this.grace = grace;
        this.threshold = threshold;
        this.restTicks = restTicks;
    }

    public void reset(double y) {
        foot = high = last = y;
        resting = 0;
        risingTicks = 0;
        strain = 0;
    }

    /** Returns true only on a new upward sample that crosses a strain threshold. */
    public boolean step(double y, double strength) {
        if (!Double.isFinite(last) || Math.abs(y - last) > MAX_TICK_TRAVEL || high - y >= DROP_RESET) {
            reset(y);
            return false;
        }
        last = y;
        if (y <= high + EPS) {
            foot = Math.min(foot, y);
            if (++resting >= restTicks) reset(y);
            return false;
        }
        resting = 0;
        risingTicks++;
        double rise = y - Math.max(high, foot + grace);
        high = y;
        if (rise <= 0 || strength <= EPS || risingTicks < 3) return false;
        strain += rise * strength;
        if (strain + EPS < threshold) return false;
        strain = Math.max(0, strain - threshold) % threshold;
        return true;
    }

    public double climbed() { return high - foot; }
    public double fraction() { return strain / threshold; }
    /** Mirror the preconditions for adding pressure without changing the motion history. */
    public boolean needsField(double y) {
        return Double.isFinite(last) && movingUp(y) && y-last<=MAX_TICK_TRAVEL
                && y>foot+grace && risingTicks>=2;
    }
    public boolean movingUp(double y) { return y > high + EPS; }
}
