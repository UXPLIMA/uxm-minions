package com.uxplima.minions.application.port;

@FunctionalInterface
public interface WorkArea {

    WorkArea EVERYWHERE = (blockX, blockZ) -> true;

    boolean covers(int blockX, int blockZ);
}
