package com.uxplima.minions.application.upgrade;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import com.uxplima.minions.application.catalogue.MinionTypes;
import com.uxplima.minions.application.port.AuditTrail;
import com.uxplima.minions.application.port.MinionRepository;
import com.uxplima.minions.application.port.Transactions;
import com.uxplima.minions.domain.Minion;
import com.uxplima.minions.domain.MinionId;
import com.uxplima.minions.domain.MinionType;

public final class ConsumeMinion {

    public sealed interface Result {

        record Upgraded(Minion into, int from, int to) implements Result {}

        record SwitchedOff() implements Result {}

        record WrongType() implements Result {}

        record WrongLevel() implements Result {}

        record SameMinion() implements Result {}

        record NotYours() implements Result {}

        record AtTop() implements Result {}

        record Unknown() implements Result {}
    }

    @FunctionalInterface
    public interface Switch {
        boolean open();
    }

    private final MinionRepository minions;

    private final Supplier<MinionTypes> types;

    private final Transactions transactions;

    private final AuditTrail audit;

    private final Switch allowed;

    public ConsumeMinion(
            MinionRepository minions,
            Supplier<MinionTypes> types,
            Transactions transactions,
            AuditTrail audit,
            Switch allowed) {
        this.minions = Objects.requireNonNull(minions, "minions");
        this.types = Objects.requireNonNull(types, "types");
        this.transactions = Objects.requireNonNull(transactions, "transactions");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.allowed = Objects.requireNonNull(allowed, "allowed");
    }

    public Result consume(MinionId consumed, MinionId into) {
        Objects.requireNonNull(consumed, "consumed");
        Objects.requireNonNull(into, "into");
        if (!allowed.open()) {
            return new Result.SwitchedOff();
        }
        if (consumed.equals(into)) {
            return new Result.SameMinion();
        }

        Optional<Result> refusal = precheck(consumed, into);
        if (refusal.isPresent()) {
            return refusal.get();
        }

        return transactions.inOne(() -> {
            Optional<Result> again = precheck(consumed, into);
            if (again.isPresent()) {
                return again.get();
            }
            Minion target = minions.byId(into).orElseThrow();
            Minion raised = target.atLevel(target.level() + 1);
            minions.remove(consumed);
            minions.save(raised);
            audit.record(AuditTrail.Kind.CONSUME, consumed, target.owner(), "into " + into);
            return new Result.Upgraded(raised, target.level(), raised.level());
        });
    }

    private Optional<Result> precheck(MinionId consumed, MinionId into) {
        Optional<Minion> food = minions.byId(consumed);
        Optional<Minion> target = minions.byId(into);
        if (food.isEmpty() || target.isEmpty()) {
            return Optional.of(new Result.Unknown());
        }
        Minion eaten = food.get();
        Minion raised = target.get();
        if (!eaten.owner().equals(raised.owner())) {
            return Optional.of(new Result.NotYours());
        }
        if (!eaten.type().equals(raised.type())) {
            return Optional.of(new Result.WrongType());
        }
        if (eaten.level() != raised.level()) {
            return Optional.of(new Result.WrongLevel());
        }
        Optional<MinionType> type = types.get().byId(raised.type());
        if (type.isEmpty()) {
            return Optional.of(new Result.Unknown());
        }
        if (!type.get().levels().holds(raised.level() + 1)) {
            return Optional.of(new Result.AtTop());
        }
        return Optional.empty();
    }
}
