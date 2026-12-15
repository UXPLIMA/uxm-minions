package com.uxplima.minions.domain.work;

public final class ActionTimer {

    private ActionTimer() {}

    public static final int FLOOR_TICKS = 1;

    public static int effectiveTicks(int baseTicks, int speedPercent) {
        if (baseTicks < 1) {
            throw new IllegalArgumentException("an action interval is at least one tick, got: " + baseTicks);
        }
        if (speedPercent < 0 || speedPercent > 100) {
            throw new IllegalArgumentException("a speed percentage is between 0 and 100, got: " + speedPercent);
        }
        long reduced = Math.round(baseTicks * (100L - speedPercent) / 100.0);
        return (int) Math.max(FLOOR_TICKS, reduced);
    }

    public static boolean isDue(long lastActionTick, long nowTick, int intervalTicks) {
        if (intervalTicks < 1) {
            throw new IllegalArgumentException("an action interval is at least one tick, got: " + intervalTicks);
        }
        return nowTick - lastActionTick >= intervalTicks;
    }
}
