package com.uxplima.minions.adapter.inbound.gui;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;

import org.bukkit.entity.Player;

import com.uxplima.minions.application.port.WorkQueue;
import com.uxplima.uxmlib.scheduler.Scheduler;

public final class ClickLane {

    private final WorkQueue queue;

    private final Scheduler scheduler;

    public ClickLane(WorkQueue queue, Scheduler scheduler) {
        this.queue = Objects.requireNonNull(queue, "queue");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    public <T> void offThread(Player player, Supplier<T> work, Consumer<T> answer) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(work, "work");
        Objects.requireNonNull(answer, "answer");
        queue.async(() -> {
            T answered = work.get();
            scheduler.entity(player, () -> answer.accept(answered));
        });
    }

    public void post(Runnable work) {
        Objects.requireNonNull(work, "work");
        queue.async(work);
    }

    public void toPlayer(Player player, Runnable work) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(work, "work");
        scheduler.entity(player, work);
    }
}
