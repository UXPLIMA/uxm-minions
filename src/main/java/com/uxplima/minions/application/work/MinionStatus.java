package com.uxplima.minions.application.work;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.minions.domain.MinionId;
import com.uxplima.minions.domain.work.WorkDecision;

public final class MinionStatus {

    private record Standing(WorkDecision decision, String detail) {

        Standing {
            Objects.requireNonNull(decision, "decision");
            Objects.requireNonNull(detail, "detail");
        }

        String path() {
            return detail.isBlank() ? decision.statusPath() : detail;
        }
    }

    private static final Standing UNVISITED = new Standing(WorkDecision.NOT_DUE, "");

    private final Map<MinionId, Standing> standings = new ConcurrentHashMap<>();

    public WorkDecision of(MinionId minion) {
        Objects.requireNonNull(minion, "minion");
        return standings.getOrDefault(minion, UNVISITED).decision();
    }

    public String pathOf(MinionId minion) {
        Objects.requireNonNull(minion, "minion");
        return standings.getOrDefault(minion, UNVISITED).path();
    }

    public void set(MinionId minion, WorkDecision decision) {
        Objects.requireNonNull(minion, "minion");
        standings.put(minion, new Standing(Objects.requireNonNull(decision, "decision"), ""));
    }

    public void blocked(MinionId minion, String reason) {
        Objects.requireNonNull(minion, "minion");
        Objects.requireNonNull(reason, "reason");
        standings.put(minion, new Standing(WorkDecision.NOT_DUE, reason));
    }

    public void forget(MinionId minion) {
        standings.remove(Objects.requireNonNull(minion, "minion"));
    }
}
