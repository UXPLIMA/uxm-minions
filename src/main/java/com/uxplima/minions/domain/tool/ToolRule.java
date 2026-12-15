package com.uxplima.minions.domain.tool;

public final class ToolRule {

    private ToolRule() {}

    public static boolean usable(int used, int maxDurability, boolean breaks) {
        if (maxDurability <= 0) {
            return true;
        }
        return used < (breaks ? maxDurability : maxDurability - 1);
    }

    public static int parkedAt(int maxDurability) {
        return maxDurability <= 0 ? 0 : maxDurability - 1;
    }
}
