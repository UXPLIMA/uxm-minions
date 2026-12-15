package com.uxplima.minions.domain;

import java.util.Locale;

public enum MinionJob {
    MINER,

    LUMBERJACK,

    FARMER,

    FISHER,

    SLAYER,

    COLLECTOR,

    FEEDER,

    SELLER,

    SPAWNER,

    HEALER,

    CUSTOM;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static MinionJob parse(String text) {
        String wanted = text.trim();
        if (wanted.indexOf(':') >= 0) {
            return CUSTOM;
        }
        for (MinionJob job : values()) {
            if (job != CUSTOM && job.name().equalsIgnoreCase(wanted)) {
                return job;
            }
        }
        throw new IllegalArgumentException("not a job: " + text);
    }

    public boolean produces() {
        return this != FEEDER && this != SELLER && this != SPAWNER && this != HEALER;
    }

    public boolean touchesWorld() {
        return this != SELLER && this != FEEDER;
    }
}
