package com.uxplima.minions.domain.limit;

import java.util.Objects;

public record LimitScope(Kind kind, String id) {

    public enum Kind {
        ISLAND,
        PLAYER
    }

    public LimitScope {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(id, "id");
        if (id.isBlank()) {
            throw new IllegalArgumentException("a limit scope carries an id");
        }
    }

    public static LimitScope island(String claimId) {
        return new LimitScope(Kind.ISLAND, claimId);
    }

    public static LimitScope player(java.util.UUID owner) {
        return new LimitScope(Kind.PLAYER, owner.toString());
    }
}
