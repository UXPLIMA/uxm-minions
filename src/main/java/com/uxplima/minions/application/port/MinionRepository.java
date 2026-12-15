package com.uxplima.minions.application.port;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.uxplima.minions.domain.ChunkKey;
import com.uxplima.minions.domain.Minion;
import com.uxplima.minions.domain.MinionId;
import com.uxplima.minions.domain.MinionTypeId;
import com.uxplima.minions.domain.limit.LimitScope;

public interface MinionRepository {

    Set<ChunkKey> occupiedChunks();

    List<Minion> inChunk(ChunkKey chunk);

    Optional<Minion> byId(MinionId id);

    List<Minion> ownedBy(UUID owner);

    Optional<Minion> at(com.uxplima.minions.domain.BlockPosition position);

    void save(Minion minion);

    void remove(MinionId id);

    void putAway(Minion minion);

    Optional<Minion> takeOut(MinionId id);

    List<Minion> storedOf(UUID owner);

    int countInChunk(ChunkKey chunk);

    int countOwnedBy(UUID owner);

    int countOwnedBy(UUID owner, MinionTypeId type);

    int countInScope(LimitScope scope);

    void assignScope(MinionId id, LimitScope scope);

    Optional<LimitScope> scopeOf(MinionId id);

    Optional<Minion> facing(com.uxplima.minions.domain.BlockPosition target);
}
