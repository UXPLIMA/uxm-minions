package com.uxplima.minions.adapter.outbound.world;

import java.util.Objects;

import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;

import com.uxplima.minions.application.port.WorkQueue;
import com.uxplima.minions.domain.BlockPosition;
import com.uxplima.uxmlib.scheduler.Scheduler;

public final class SchedulerWorkQueue implements WorkQueue {

    private final Server server;

    private final Scheduler scheduler;

    public SchedulerWorkQueue(Server server, Scheduler scheduler) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @Override
    public void atBlock(BlockPosition where, Runnable work) {
        Objects.requireNonNull(where, "where");
        Objects.requireNonNull(work, "work");
        World world = server.getWorld(where.world());
        if (world == null) {
            return;
        }
        scheduler.region(new Location(world, where.x(), where.y(), where.z()), work);
    }

    @Override
    public void async(Runnable work) {
        Objects.requireNonNull(work, "work");
        scheduler.async(work);
    }
}
