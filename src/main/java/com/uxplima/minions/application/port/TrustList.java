package com.uxplima.minions.application.port;

import java.util.List;
import java.util.UUID;

import com.uxplima.minions.domain.MinionId;

public interface TrustList {

    List<UUID> trustedOn(MinionId minion);

    boolean isTrusted(MinionId minion, UUID player);

    void trust(MinionId minion, UUID player);

    void untrust(MinionId minion, UUID player);
}
