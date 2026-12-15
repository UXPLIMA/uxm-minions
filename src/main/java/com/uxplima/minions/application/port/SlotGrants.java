package com.uxplima.minions.application.port;

import java.util.UUID;

public interface SlotGrants {

    int grantedTo(UUID player);

    void grant(UUID player, int slots);
}
