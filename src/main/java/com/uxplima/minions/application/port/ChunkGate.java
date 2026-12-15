package com.uxplima.minions.application.port;

import com.uxplima.minions.domain.ChunkKey;

@FunctionalInterface
public interface ChunkGate {

    boolean isLoaded(ChunkKey chunk);
}
