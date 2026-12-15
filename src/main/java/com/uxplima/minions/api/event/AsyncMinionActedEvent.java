package com.uxplima.minions.api.event;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import org.bukkit.Location;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.ItemStack;

import com.uxplima.minions.domain.MinionId;
import com.uxplima.minions.domain.MinionTypeId;

public final class AsyncMinionActedEvent extends Event implements MinionAction {

    private static final HandlerList HANDLERS = new HandlerList();

    private final MinionId minion;

    private final UUID owner;

    private final MinionTypeId type;

    private final int level;

    private final Location where;

    private final List<ItemStack> produced;

    public AsyncMinionActedEvent(
            MinionId minion, UUID owner, MinionTypeId type, int level, Location where, List<ItemStack> produced) {
        super(true);
        this.minion = Objects.requireNonNull(minion, "minion");
        this.owner = Objects.requireNonNull(owner, "owner");
        this.type = Objects.requireNonNull(type, "type");
        this.level = level;
        this.where = Objects.requireNonNull(where, "where").clone();
        this.produced = List.copyOf(Objects.requireNonNull(produced, "produced"));
    }

    @Override
    public MinionId minion() {
        return minion;
    }

    @Override
    public UUID owner() {
        return owner;
    }

    @Override
    public MinionTypeId type() {
        return type;
    }

    @Override
    public int level() {
        return level;
    }

    @Override
    public Location where() {
        return where.clone();
    }

    public List<ItemStack> produced() {
        return produced;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
