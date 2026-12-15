package com.uxplima.minions.adapter.outbound.world;

import java.util.Objects;

import org.bukkit.Server;
import org.bukkit.World;

import com.uxplima.minions.application.port.ChunkGate;
import com.uxplima.minions.domain.ChunkKey;

public final class BukkitChunkGate implements ChunkGate {

    private final Server server;

    public BukkitChunkGate(Server server) {
        this.server = Objects.requireNonNull(server, "server");
    }

    @Override
    public boolean isLoaded(ChunkKey chunk) {
        Objects.requireNonNull(chunk, "chunk");
        World world = server.getWorld(chunk.world());
        return world != null && world.isChunkLoaded(chunk.x(), chunk.z());
    }
}
