package com.uxplima.minions.application.port;

import com.uxplima.minions.domain.MinionId;

public interface Bank {

    double balanceOf(MinionId minion);

    void deposit(MinionId minion, double amount);

    double withdraw(MinionId minion);
}
