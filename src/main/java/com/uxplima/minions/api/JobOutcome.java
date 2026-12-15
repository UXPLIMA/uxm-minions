package com.uxplima.minions.api;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

public record JobOutcome(List<Produced> produced, String blockedReason) {

    public record Produced(String material, int amount) {

        public Produced {
            Objects.requireNonNull(material, "material");
            if (material.isBlank()) {
                throw new IllegalArgumentException("a produced entry names a material");
            }
            material = material.trim().toUpperCase(Locale.ROOT);
            if (amount < 1) {
                throw new IllegalArgumentException("a produced entry is at least one item, got: " + amount);
            }
        }
    }

    public JobOutcome {
        produced = List.copyOf(Objects.requireNonNull(produced, "produced"));
        Objects.requireNonNull(blockedReason, "blockedReason");
        if (!produced.isEmpty() && !blockedReason.isBlank()) {
            throw new IllegalArgumentException("an action that produced something is not blocked");
        }
    }

    public static JobOutcome of(List<Produced> produced) {
        return new JobOutcome(produced, "");
    }

    public static JobOutcome nothing() {
        return new JobOutcome(List.of(), "");
    }

    public static JobOutcome blocked(String reason) {
        Objects.requireNonNull(reason, "reason");
        if (reason.isBlank()) {
            throw new IllegalArgumentException("a blocked action says why");
        }
        return new JobOutcome(List.of(), reason);
    }

    public boolean blocked() {
        return !blockedReason.isBlank();
    }
}
