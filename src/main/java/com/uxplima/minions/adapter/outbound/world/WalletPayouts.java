package com.uxplima.minions.adapter.outbound.world;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Function;
import java.util.function.Supplier;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.minions.adapter.outbound.economy.MinionsWallet;
import com.uxplima.minions.application.port.Payouts;
import com.uxplima.uxmlib.scheduler.Scheduler;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

public final class WalletPayouts implements Payouts {

    private static final long HOP_TIMEOUT_SECONDS = 5;

    private final Server server;
    private final Scheduler scheduler;
    private final MinionsWallet wallet;
    private final Supplier<String> currency;
    private final Logger logger;

    public WalletPayouts(
            Server server, Scheduler scheduler, MinionsWallet wallet, Supplier<String> currency, Logger logger) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.wallet = Objects.requireNonNull(wallet, "wallet");
        this.currency = Objects.requireNonNull(currency, "currency");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    @Override
    public boolean available() {
        return wallet.problemWith(currency.get()).isEmpty();
    }

    @Override
    public Payment pay(UUID owner, double amount) {
        Objects.requireNonNull(owner, "owner");
        if (amount <= 0) {
            return Payment.PAID;
        }
        @Nullable Player online = server.getPlayer(owner);
        if (online == null) {
            return Payment.AWAY;
        }
        return onTheirThread(online, player -> wallet.deposit(player, currency.get(), amount), false)
                ? Payment.PAID
                : Payment.REFUSED;
    }

    @Override
    public boolean charge(UUID player, double amount) {
        Objects.requireNonNull(player, "player");
        if (amount <= 0) {
            return true;
        }
        @Nullable Player online = server.getPlayer(player);
        if (online == null) {
            return false;
        }
        return onTheirThread(online, paying -> wallet.withdraw(paying, currency.get(), amount), false);
    }

    private <T> T onTheirThread(Player online, Function<Player, T> work, T fallback) {
        if (server.isOwnedByCurrentRegion(online)) {
            return work.apply(online);
        }
        CompletableFuture<T> answer = new CompletableFuture<>();
        scheduler.entity(online, () -> {
            try {
                answer.complete(work.apply(online));
            } catch (RuntimeException failed) {
                answer.completeExceptionally(failed);
            }
        });
        try {
            return answer.get(HOP_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return fallback;
        } catch (ExecutionException | TimeoutException failed) {
            logger.warn("The balance of {} could not be reached in time, so no money moved.", online.getName(), failed);
            return fallback;
        }
    }
}
