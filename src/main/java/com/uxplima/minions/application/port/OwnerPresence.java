package com.uxplima.minions.application.port;

import java.util.UUID;

@FunctionalInterface
public interface OwnerPresence {

    boolean isOnline(UUID owner);
}
