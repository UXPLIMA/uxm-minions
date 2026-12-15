package com.uxplima.minions.adapter.outbound;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import com.uxplima.minions.adapter.outbound.store.SqlLedger;
import com.uxplima.minions.application.port.MinionRepository;
import com.uxplima.minions.application.port.SlotGrants;
import com.uxplima.minions.domain.Minion;
import com.uxplima.minions.domain.MinionTypeId;

public final class OwnerSweep {

    private final OwnerFacts facts;

    private final MinionRepository minions;

    private final SlotGrants grants;

    private final SqlLedger ledger;

    public OwnerSweep(OwnerFacts facts, MinionRepository minions, SlotGrants grants, SqlLedger ledger) {
        this.facts = Objects.requireNonNull(facts, "facts");
        this.minions = Objects.requireNonNull(minions, "minions");
        this.grants = Objects.requireNonNull(grants, "grants");
        this.ledger = Objects.requireNonNull(ledger, "ledger");
    }

    public void sweep() {
        Set<UUID> asked = facts.takeAsked();
        for (UUID holding : facts.holding()) {
            if (!asked.contains(holding)) {
                facts.forget(holding);
            }
        }
        for (UUID wanted : asked) {
            facts.publish(wanted, read(wanted));
        }
    }

    private OwnerSnapshot read(UUID owner) {
        List<Minion> placed = minions.ownedBy(owner);
        Map<MinionTypeId, Integer> perType = new HashMap<>();
        for (Minion minion : placed) {
            perType.merge(minion.type(), 1, Integer::sum);
        }
        return new OwnerSnapshot(placed.size(), perType, grants.grantedTo(owner), ledger.totalPaidTo(owner));
    }
}
