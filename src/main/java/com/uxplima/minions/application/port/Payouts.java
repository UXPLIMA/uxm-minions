package com.uxplima.minions.application.port;

import java.util.UUID;

public interface Payouts {

    enum Payment {
        PAID,

        AWAY,

        REFUSED
    }

    boolean available();

    Payment pay(UUID owner, double amount);

    boolean charge(UUID player, double amount);
}
