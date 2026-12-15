package com.uxplima.minions.application.work;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.DoubleSupplier;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import com.uxplima.minions.application.catalogue.MinionTypes;
import com.uxplima.minions.application.port.ChunkGate;
import com.uxplima.minions.application.port.ExperienceGrant;
import com.uxplima.minions.application.port.JobRunner;
import com.uxplima.minions.application.port.Ledger;
import com.uxplima.minions.application.port.MinionRepository;
import com.uxplima.minions.application.port.OutputSink;
import com.uxplima.minions.application.port.OwnerPresence;
import com.uxplima.minions.application.port.WorkQueue;
import com.uxplima.minions.domain.ChunkKey;
import com.uxplima.minions.domain.Minion;
import com.uxplima.minions.domain.MinionLevel;
import com.uxplima.minions.domain.MinionType;
import com.uxplima.minions.domain.experience.ExperienceRule;
import com.uxplima.minions.domain.stock.StockItem;
import com.uxplima.minions.domain.work.WorkConditions;
import com.uxplima.minions.domain.work.WorkDecision;
import com.uxplima.minions.domain.work.WorkGate;

public final class MinionTick {

    private final MinionRepository minions;

    private final Supplier<MinionTypes> types;

    private final OwnerPresence presence;

    private final ChunkGate chunks;

    private final ActionClock clock;

    private final MinionStatus status;

    private final Supplier<FuelPolicy> fuel;

    private final WorkQueue queue;

    private final JobRunner jobs;

    private final OutputSink output;

    private final ToolPolicy tools;

    private final Ledger ledger;

    private final DoubleSupplier roll;

    private final ExperienceGrant experience;

    private final Supplier<ExperienceRule> experienceRule;

    private final IntSupplier actionsPerPass;

    private int resumeAt;

    public MinionTick(
            MinionRepository minions,
            Supplier<MinionTypes> types,
            OwnerPresence presence,
            ChunkGate chunks,
            ActionClock clock,
            MinionStatus status,
            Supplier<FuelPolicy> fuel,
            WorkQueue queue,
            JobRunner jobs,
            OutputSink output,
            ToolPolicy tools,
            Ledger ledger,
            DoubleSupplier roll,
            ExperienceGrant experience,
            Supplier<ExperienceRule> experienceRule,
            IntSupplier actionsPerPass) {
        this.minions = Objects.requireNonNull(minions, "minions");
        this.types = Objects.requireNonNull(types, "types");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.chunks = Objects.requireNonNull(chunks, "chunks");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.status = Objects.requireNonNull(status, "status");
        this.fuel = Objects.requireNonNull(fuel, "fuel");
        this.queue = Objects.requireNonNull(queue, "queue");
        this.jobs = Objects.requireNonNull(jobs, "jobs");
        this.output = Objects.requireNonNull(output, "output");
        this.tools = Objects.requireNonNull(tools, "tools");
        this.ledger = Objects.requireNonNull(ledger, "ledger");
        this.roll = Objects.requireNonNull(roll, "roll");
        this.experience = Objects.requireNonNull(experience, "experience");
        this.experienceRule = Objects.requireNonNull(experienceRule, "experienceRule");
        this.actionsPerPass = Objects.requireNonNull(actionsPerPass, "actionsPerPass");
    }

    public MinionTick(
            MinionRepository minions,
            Supplier<MinionTypes> types,
            OwnerPresence presence,
            ChunkGate chunks,
            ActionClock clock,
            MinionStatus status,
            Supplier<FuelPolicy> fuel,
            WorkQueue queue,
            JobRunner jobs,
            OutputSink output,
            ToolPolicy tools,
            Ledger ledger) {
        this(
                minions,
                types,
                presence,
                chunks,
                clock,
                status,
                fuel,
                queue,
                jobs,
                output,
                tools,
                ledger,
                () -> ThreadLocalRandom.current().nextDouble(),
                (owner, amount) -> {},
                ExperienceRule::none,
                () -> 0);
    }

    public void walk(long nowTick) {
        List<ChunkKey> occupied = List.copyOf(minions.occupiedChunks());
        if (occupied.isEmpty()) {
            return;
        }
        int budget = Math.max(0, actionsPerPass.getAsInt());
        int posted = 0;
        int start = Math.floorMod(resumeAt, occupied.size());
        for (int step = 0; step < occupied.size(); step++) {
            int at = (start + step) % occupied.size();
            ChunkKey chunk = occupied.get(at);
            boolean loaded = chunks.isLoaded(chunk);
            for (Minion minion : minions.inChunk(chunk)) {
                if (visit(minion, loaded, nowTick)) {
                    posted++;
                }
                if (budget > 0 && posted >= budget) {
                    resumeAt = at + 1;
                    return;
                }
            }
        }
        resumeAt = 0;
    }

    private boolean visit(Minion minion, boolean chunkLoaded, long nowTick) {
        boolean ownerOnline = presence.isOnline(minion.owner());
        WorkDecision gates = WorkGate.decide(new WorkConditions(ownerOnline, chunkLoaded, true, true, true));
        if (!gates.works()) {
            status.set(minion.id(), gates);
            return false;
        }

        Optional<MinionType> found = types.get().byId(minion.type());
        if (found.isEmpty()) {
            status.set(minion.id(), WorkDecision.NOT_DUE);
            return false;
        }
        MinionType type = found.get();
        MinionLevel level =
                type.levels().at(Math.min(minion.level(), type.levels().top()));

        WorkDecision decision = decisionFor(minion, type, level, ownerOnline, chunkLoaded, nowTick);
        status.set(minion.id(), decision);
        if (!decision.works()) {
            return false;
        }
        handOver(minion, type, level, nowTick);
        return true;
    }

    private WorkDecision decisionFor(
            Minion minion, MinionType type, MinionLevel level, boolean ownerOnline, boolean chunkLoaded, long nowTick) {
        int interval = tools.shorten(minion, fuel.get().intervalTicks(minion, level));
        boolean due = clock.isDue(minion.id(), nowTick, interval);
        boolean fuelled = fuel.get().canAct(minion, level);
        boolean room = !type.job().produces() || output.hasRoom(minion, level);
        WorkDecision decision = WorkGate.decide(new WorkConditions(ownerOnline, chunkLoaded, due, fuelled, room));
        if (decision == WorkDecision.OUTPUT_FULL) {
            return output.whyNoRoom(minion, level);
        }
        return decision.works() && !tools.usable(minion, level) ? WorkDecision.TOOL_WORN : decision;
    }

    private void handOver(Minion minion, MinionType type, MinionLevel level, long nowTick) {
        if (type.job().touchesWorld()) {
            queue.atBlock(
                    minion.position(), () -> act(minion, type, level, nowTick, jobs.onTheBlock(minion, type, level)));
            return;
        }
        queue.async(() -> act(minion, type, level, nowTick, jobs.onTheLane(minion, type, level)));
    }

    private void act(Minion minion, MinionType type, MinionLevel level, long nowTick, JobRunner.Yield yield) {
        if (yield.blocked()) {
            status.blocked(minion.id(), yield.reason());
            return;
        }

        List<StockItem> produced =
                tools.multiply(minion, level.multiply().applyTo(yield.produced(), roll.getAsDouble()));

        if (!delivered(minion, level, produced)) {
            return;
        }

        grantExperience(minion, type, produced);
        spendAndMark(minion, level, nowTick, produced);
    }

    private void grantExperience(Minion minion, MinionType type, List<StockItem> produced) {
        int earned = type.experience().appliedTo(experienceRule.get()).forAction(produced);
        if (earned > 0) {
            experience.grant(minion.owner(), earned);
        }
    }

    private void spendAndMark(Minion minion, MinionLevel level, long nowTick, List<StockItem> produced) {
        Minion after = minion.afterAction(fuel.get().spend(minion, level));
        tools.spend(minion, level);
        clock.acted(minion.id(), nowTick);
        status.set(minion.id(), WorkDecision.WORK);
        writeDown(minion, after, produced);
    }

    private boolean delivered(Minion minion, MinionLevel level, List<StockItem> produced) {
        if (produced.isEmpty()) {
            return true;
        }
        OutputSink.Outcome outcome = output.deliver(minion, level, produced);
        if (outcome == OutputSink.Outcome.DELIVERED) {
            return true;
        }
        status.set(
                minion.id(),
                outcome == OutputSink.Outcome.FULL ? WorkDecision.OUTPUT_FULL : output.whyNoRoom(minion, level));
        return false;
    }

    private void writeDown(Minion minion, Minion after, List<StockItem> produced) {
        queue.async(() -> {
            minions.save(after);
            for (StockItem item : produced) {
                ledger.produced(minion.id(), minion.owner(), item.material(), item.amount());
            }
        });
    }
}
