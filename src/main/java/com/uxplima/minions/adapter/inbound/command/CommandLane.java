package com.uxplima.minions.adapter.inbound.command;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;

import org.bukkit.entity.Player;

import com.uxplima.minions.application.port.WorkQueue;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.message.Messages;

public final class CommandLane {

    private final WorkQueue queue;

    private final Scheduler scheduler;

    private final Messages messages;

    public CommandLane(WorkQueue queue, Scheduler scheduler, Messages messages) {
        this.queue = Objects.requireNonNull(queue, "queue");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");
    }

    public <T> void offThread(Sender sender, Supplier<T> work, Consumer<T> answer) {
        Objects.requireNonNull(sender, "sender");
        Objects.requireNonNull(work, "work");
        Objects.requireNonNull(answer, "answer");
        queue.async(() -> {
            T answered = work.get();
            toSender(sender, () -> answer.accept(answered));
        });
    }

    public void reply(Sender sender, Supplier<Reply> work) {
        Objects.requireNonNull(sender, "sender");
        Objects.requireNonNull(work, "work");
        offThread(sender, work, reply -> reply.sendTo(messages, sender.bukkit()));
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

    public void toSender(Sender sender, Runnable work) {
        Objects.requireNonNull(sender, "sender");
        Objects.requireNonNull(work, "work");
        if (sender.bukkit() instanceof Player player) {
            scheduler.entity(player, work);
            return;
        }
        scheduler.global(work);
    }
}
