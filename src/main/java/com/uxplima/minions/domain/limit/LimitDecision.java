package com.uxplima.minions.domain.limit;

import com.uxplima.minions.domain.MinionTypeId;

public sealed interface LimitDecision {

    record Allowed() implements LimitDecision {}

    record OverTotal(int limit, int placed) implements LimitDecision {}

    record OverType(MinionTypeId type, int limit, int placed) implements LimitDecision {}

    record OverChunkDensity(int limit, int placed) implements LimitDecision {}

    record WorldNotAllowed(String world) implements LimitDecision {}

    default boolean allowed() {
        return this instanceof Allowed;
    }
}
