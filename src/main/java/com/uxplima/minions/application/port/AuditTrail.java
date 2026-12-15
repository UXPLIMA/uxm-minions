package com.uxplima.minions.application.port;

import java.util.UUID;

import com.uxplima.minions.domain.MinionId;

public interface AuditTrail {

    enum Kind {
        PLACE,
        BREAK,
        PICKUP,
        UPGRADE,
        CONSUME,
        RESTORE,
        REFUSED_DUPLICATE
    }

    void record(Kind kind, MinionId minion, UUID actor, String detail);
}
