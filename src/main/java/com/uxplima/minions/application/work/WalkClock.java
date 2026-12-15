package com.uxplima.minions.application.work;

import java.util.Objects;
import java.util.function.LongSupplier;

public final class WalkClock {

    private static final long NANOS_PER_TICK = 50_000_000L;

    private final LongSupplier nanos;

    private final long start;

    public WalkClock() {
        this(System::nanoTime);
    }

    WalkClock(LongSupplier nanos) {
        this.nanos = Objects.requireNonNull(nanos, "nanos");
        this.start = nanos.getAsLong();
    }

    public long ticks() {
        return Math.max(0L, (nanos.getAsLong() - start) / NANOS_PER_TICK);
    }
}
