package com.uxplima.minions.adapter.outbound.claim;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BooleanSupplier;

import com.uxplima.minions.application.port.Claims;
import com.uxplima.minions.application.port.WorkArea;
import com.uxplima.minions.domain.BlockPosition;
import com.uxplima.minions.domain.Minion;

public final class ClaimFence {

    private final Claims claims;

    private final BooleanSupplier insideClaimOnly;

    public ClaimFence(Claims claims, BooleanSupplier insideClaimOnly) {
        this.claims = Objects.requireNonNull(claims, "claims");
        this.insideClaimOnly = Objects.requireNonNull(insideClaimOnly, "insideClaimOnly");
    }

    public WorkArea around(Minion minion) {
        Objects.requireNonNull(minion, "minion");
        if (!insideClaimOnly.getAsBoolean() || !claims.installed()) {
            return WorkArea.EVERYWHERE;
        }
        Optional<String> home = claims.claimAt(minion.position());
        if (home.isEmpty()) {
            return WorkArea.EVERYWHERE;
        }
        String claim = home.get();
        String world = minion.position().world();
        int y = minion.position().y();
        Map<Long, Boolean> answered = new HashMap<>();
        return (x, z) -> answered.computeIfAbsent(
                key(x, z),
                ignored -> claim.equals(
                        claims.claimAt(new BlockPosition(world, x, y, z)).orElse("")));
    }

    private static long key(int x, int z) {
        return ((long) x << 32) ^ (z & 0xffffffffL);
    }
}
