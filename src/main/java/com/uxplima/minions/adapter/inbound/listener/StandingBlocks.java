package com.uxplima.minions.adapter.inbound.listener;

import java.util.Collection;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.minions.domain.BlockPosition;
import com.uxplima.minions.domain.ChunkKey;

public final class StandingBlocks {

    private final Set<BlockPosition> standing = ConcurrentHashMap.newKeySet();

    public boolean holds(BlockPosition where) {
        Objects.requireNonNull(where, "where");
        return standing.contains(where);
    }

    public void add(BlockPosition where) {
        Objects.requireNonNull(where, "where");
        standing.add(where);
    }

    public void forget(BlockPosition where) {
        Objects.requireNonNull(where, "where");
        standing.remove(where);
    }

    public void refill(ChunkKey chunk, Collection<BlockPosition> blocks) {
        Objects.requireNonNull(chunk, "chunk");
        Objects.requireNonNull(blocks, "blocks");
        standing.removeIf(held -> held.chunk().equals(chunk) && !blocks.contains(held));
        standing.addAll(blocks);
    }

    public int size() {
        return standing.size();
    }

    public void forgetAll() {
        standing.clear();
    }
}
