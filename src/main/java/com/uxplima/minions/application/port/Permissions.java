package com.uxplima.minions.application.port;

import java.util.UUID;

@FunctionalInterface
public interface Permissions {

    boolean has(UUID player, String node);
}
