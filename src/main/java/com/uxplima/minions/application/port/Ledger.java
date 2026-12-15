package com.uxplima.minions.application.port;

import java.util.UUID;

import com.uxplima.minions.domain.MinionId;

public interface Ledger {

    void produced(MinionId minion, UUID owner, String material, int amount);

    void paid(MinionId minion, UUID owner, double amount);
}
