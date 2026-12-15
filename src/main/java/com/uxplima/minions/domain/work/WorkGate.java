package com.uxplima.minions.domain.work;

import java.util.Objects;

public final class WorkGate {

    private WorkGate() {}

    public static WorkDecision decide(WorkConditions conditions) {
        Objects.requireNonNull(conditions, "conditions");
        if (!conditions.ownerOnline()) {
            return WorkDecision.OWNER_OFFLINE;
        }
        if (!conditions.chunkLoaded()) {
            return WorkDecision.CHUNK_UNLOADED;
        }
        if (!conditions.due()) {
            return WorkDecision.NOT_DUE;
        }
        if (!conditions.fuelAvailable()) {
            return WorkDecision.NO_FUEL;
        }
        if (!conditions.roomForOutput()) {
            return WorkDecision.OUTPUT_FULL;
        }
        return WorkDecision.WORK;
    }
}
