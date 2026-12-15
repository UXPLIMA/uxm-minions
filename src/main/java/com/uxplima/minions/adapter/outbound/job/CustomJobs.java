package com.uxplima.minions.adapter.outbound.job;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.minions.api.JobOutcome;
import com.uxplima.minions.api.JobRequest;
import com.uxplima.minions.api.MinionJobProvider;
import com.uxplima.minions.api.MinionJobs;
import com.uxplima.minions.application.port.JobRunner;
import com.uxplima.minions.domain.Minion;
import com.uxplima.minions.domain.MinionLevel;
import com.uxplima.minions.domain.MinionType;
import com.uxplima.minions.domain.stock.StockItem;

public final class CustomJobs {

    static final String JOB_FAILED = "job-failed";

    private CustomJobs() {}

    public static JobRunner.Yield perform(MinionJobs jobs, Minion minion, MinionType type, MinionLevel level) {
        Objects.requireNonNull(jobs, "jobs");
        Objects.requireNonNull(minion, "minion");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(level, "level");
        Optional<MinionJobProvider> provider = jobs.byId(type.customJob());
        if (provider.isEmpty()) {
            return JobRunner.Yield.blocked(BukkitJobRunner.NO_SUCH_JOB);
        }
        try {
            return yieldOf(provider.get().perform(requestFor(minion, type, level)));
        } catch (RuntimeException failure) {
            return JobRunner.Yield.blocked(JOB_FAILED);
        }
    }

    private static JobRequest requestFor(Minion minion, MinionType type, MinionLevel level) {
        return new JobRequest(
                minion.id().value(),
                minion.owner(),
                type.id().value(),
                level.level(),
                minion.position().world(),
                minion.position().x(),
                minion.position().y(),
                minion.position().z(),
                minion.facing().name().toLowerCase(java.util.Locale.ROOT),
                level.range(),
                level.storageSlots());
    }

    private static JobRunner.Yield yieldOf(JobOutcome outcome) {
        if (outcome.blocked()) {
            return JobRunner.Yield.blocked(outcome.blockedReason());
        }
        List<StockItem> produced = new ArrayList<>(outcome.produced().size());
        for (JobOutcome.Produced entry : outcome.produced()) {
            produced.add(new StockItem(entry.material(), entry.amount()));
        }
        return JobRunner.Yield.of(List.copyOf(produced));
    }
}
