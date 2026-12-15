package com.uxplima.minions.application.upgrade;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import com.uxplima.minions.application.catalogue.MinionTypes;
import com.uxplima.minions.application.catalogue.UpgradeBlocks;
import com.uxplima.minions.application.port.AuditTrail;
import com.uxplima.minions.application.port.LevelPayment;
import com.uxplima.minions.application.port.MinionRepository;
import com.uxplima.minions.application.port.WorkQueue;
import com.uxplima.minions.domain.Minion;
import com.uxplima.minions.domain.MinionId;
import com.uxplima.minions.domain.MinionType;
import com.uxplima.minions.domain.upgrade.LevelBlocks;

public final class UpgradeMinion {

    public sealed interface Result {

        record Upgraded(Minion minion, int from, int to) implements Result {}

        record AtTop(int level) implements Result {}

        record Missing(String message) implements Result {}

        record NotPaid(String reason) implements Result {}

        record Unknown() implements Result {}
    }

    private final MinionRepository minions;

    private final Supplier<MinionTypes> types;

    private final Supplier<UpgradeBlocks> blocks;

    private final LevelPayment payment;

    private final AuditTrail audit;

    private final WorkQueue queue;

    public UpgradeMinion(
            MinionRepository minions,
            Supplier<MinionTypes> types,
            Supplier<UpgradeBlocks> blocks,
            LevelPayment payment,
            AuditTrail audit,
            WorkQueue queue) {
        this.minions = Objects.requireNonNull(minions, "minions");
        this.types = Objects.requireNonNull(types, "types");
        this.blocks = Objects.requireNonNull(blocks, "blocks");
        this.payment = Objects.requireNonNull(payment, "payment");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.queue = Objects.requireNonNull(queue, "queue");
    }

    public Result upgrade(Minion minion) {
        Objects.requireNonNull(minion, "minion");
        MinionId id = minion.id();
        Optional<MinionType> type = types.get().byId(minion.type());
        if (type.isEmpty()) {
            return new Result.Unknown();
        }
        int next = minion.level() + 1;
        if (!type.get().levels().holds(next)) {
            return new Result.AtTop(minion.level());
        }
        Optional<LevelBlocks> block = blocks.get().of(minion.type(), next);
        if (block.isEmpty()) {
            return new Result.Unknown();
        }

        Optional<Result> refused = charge(minion, block.get());
        if (refused.isPresent()) {
            return refused.get();
        }

        Minion raised = minion.atLevel(next);
        queue.async(() -> {
            minions.save(raised);
            audit.record(AuditTrail.Kind.UPGRADE, id, minion.owner(), minion.level() + " to " + next);
        });
        return new Result.Upgraded(raised, minion.level(), next);
    }

    private Optional<Result> charge(Minion minion, LevelBlocks block) {
        LevelPayment.Check check = payment.check(minion, block);
        if (check instanceof LevelPayment.Check.Missing missing) {
            return Optional.of(new Result.Missing(missing.message()));
        }
        if (check instanceof LevelPayment.Check.NoPlayer) {
            return Optional.of(new Result.NotPaid("owner-offline"));
        }
        return payment.payAndReward(minion, block).map(Result.NotPaid::new);
    }
}
