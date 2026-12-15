package com.uxplima.minions.application.port;

import java.util.UUID;

@FunctionalInterface
public interface ExperienceGrant {

    void grant(UUID owner, int amount);
}
