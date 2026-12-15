package com.uxplima.minions.adapter.outbound.migrate;

import java.util.List;
import java.util.Objects;

public record MigrationReport(int found, int written, int skipped, List<String> notCarried, List<String> looked) {

    public MigrationReport {
        notCarried = List.copyOf(Objects.requireNonNull(notCarried, "notCarried"));
        looked = List.copyOf(Objects.requireNonNull(looked, "looked"));
    }

    public static MigrationReport nothingFound(List<String> looked) {
        return new MigrationReport(0, 0, 0, List.of(), looked);
    }

    public boolean foundSomething() {
        return found > 0;
    }
}
