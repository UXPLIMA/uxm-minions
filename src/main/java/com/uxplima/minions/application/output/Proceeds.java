package com.uxplima.minions.application.output;

import java.util.Objects;
import java.util.UUID;
import java.util.function.BooleanSupplier;

import com.uxplima.minions.application.port.Bank;
import com.uxplima.minions.application.port.Payouts;
import com.uxplima.minions.domain.MinionId;

public final class Proceeds {

    private final Payouts payouts;

    private final Bank bank;

    private final BooleanSupplier banking;

    public Proceeds(Payouts payouts, Bank bank, BooleanSupplier banking) {
        this.payouts = Objects.requireNonNull(payouts, "payouts");
        this.bank = Objects.requireNonNull(bank, "bank");
        this.banking = Objects.requireNonNull(banking, "banking");
    }

    public boolean available() {
        return payouts.available();
    }

    public boolean credit(MinionId minion, UUID owner, double amount) {
        Objects.requireNonNull(minion, "minion");
        Objects.requireNonNull(owner, "owner");
        if (banking.getAsBoolean()) {
            bank.deposit(minion, amount);
            return true;
        }
        return switch (payouts.pay(owner, amount)) {
            case PAID -> true;
            case AWAY -> {
                bank.deposit(minion, amount);
                yield true;
            }
            case REFUSED -> false;
        };
    }
}
