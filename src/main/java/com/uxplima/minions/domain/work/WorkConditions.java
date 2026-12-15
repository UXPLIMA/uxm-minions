package com.uxplima.minions.domain.work;

public record WorkConditions(
        boolean ownerOnline, boolean chunkLoaded, boolean due, boolean fuelAvailable, boolean roomForOutput) {}
