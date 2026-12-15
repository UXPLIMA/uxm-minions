package com.uxplima.minions.adapter.outbound.world;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.minions.application.port.ExperienceGrant;
import com.uxplima.uxmlib.scheduler.Scheduler;

public final class BukkitExperience implements ExperienceGrant {

    private final Server server;

    private final Scheduler scheduler;

    public BukkitExperience(Server server, Scheduler scheduler) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @Override
    public void grant(UUID owner, int amount) {
        Objects.requireNonNull(owner, "owner");
        if (amount <= 0) {
            return;
        }
        Player player = server.getPlayer(owner);
        if (player == null) {
            return;
        }
        scheduler.entity(player, () -> player.giveExp(amount));
    }
}
