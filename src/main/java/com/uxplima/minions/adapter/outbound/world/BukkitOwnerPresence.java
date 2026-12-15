package com.uxplima.minions.adapter.outbound.world;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.minions.application.port.OwnerPresence;

public final class BukkitOwnerPresence implements OwnerPresence {

    private final Server server;

    public BukkitOwnerPresence(Server server) {
        this.server = Objects.requireNonNull(server, "server");
    }

    @Override
    public boolean isOnline(UUID owner) {
        Objects.requireNonNull(owner, "owner");
        Player player = server.getPlayer(owner);
        return player != null && player.isOnline();
    }
}
