package com.uxplima.minions.adapter.outbound.world;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.minions.application.port.Permissions;

public final class BukkitPermissions implements Permissions {

    private final Server server;

    public BukkitPermissions(Server server) {
        this.server = Objects.requireNonNull(server, "server");
    }

    @Override
    public boolean has(UUID player, String node) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(node, "node");
        if (node.isBlank()) {
            return true;
        }
        Player online = server.getPlayer(player);
        return online != null && online.hasPermission(node);
    }
}
