package com.uxplima.minions.adapter.outbound.migrate;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import com.uxplima.minions.application.catalogue.MinionTypes;
import com.uxplima.minions.application.port.AuditTrail;
import com.uxplima.minions.application.port.MinionRepository;
import com.uxplima.minions.domain.Minion;
import com.uxplima.minions.domain.MinionId;
import com.uxplima.minions.domain.MinionName;
import com.uxplima.minions.domain.MinionType;
import com.uxplima.minions.domain.MinionTypeId;
import com.uxplima.minions.domain.limit.LimitScope;

public final class Migrations {

    private final MinionRepository minions;

    private final Supplier<MinionTypes> types;

    private final AuditTrail audit;

    private final JetsMinionsData jets;

    private final LitMinionsData lit;

    public Migrations(
            MinionRepository minions,
            Supplier<MinionTypes> types,
            AuditTrail audit,
            JetsMinionsData jets,
            LitMinionsData lit) {
        this.minions = Objects.requireNonNull(minions, "minions");
        this.types = Objects.requireNonNull(types, "types");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.jets = Objects.requireNonNull(jets, "jets");
        this.lit = Objects.requireNonNull(lit, "lit");
    }

    public MigrationReport fromJetsMinions(Path pluginsFolder, String source) {
        Objects.requireNonNull(pluginsFolder, "pluginsFolder");
        List<Path> looked = source.isBlank()
                ? List.of(
                        pluginsFolder.resolve(Path.of("JetsMinions", "players.yml")),
                        pluginsFolder.resolve(Path.of("JetsMinions", "players.db")))
                : List.of(Path.of(source));
        for (Path where : looked) {
            List<ForeignMinion> read = jets.read(where);
            if (!read.isEmpty()) {
                return write(read, JetsMinionsData.notCarried(), names(looked));
            }
        }
        return MigrationReport.nothingFound(names(looked));
    }

    public MigrationReport fromLitMinions(Path pluginsFolder, String source) {
        Objects.requireNonNull(pluginsFolder, "pluginsFolder");
        String url = source.isBlank()
                ? "jdbc:sqlite:" + pluginsFolder.resolve(Path.of("LitMinions", "database.db"))
                : source;
        List<ForeignMinion> read = lit.read(url);
        return read.isEmpty()
                ? MigrationReport.nothingFound(List.of(url))
                : write(read, LitMinionsData.notCarried(), List.of(url));
    }

    private MigrationReport write(List<ForeignMinion> read, List<String> notCarried, List<String> looked) {
        int written = 0;
        int skipped = 0;
        List<String> reasons = new ArrayList<>(notCarried);
        for (ForeignMinion foreign : read) {
            Optional<MinionType> type = ours(foreign.type());
            if (type.isEmpty()) {
                skipped++;
                reasons.add("a minion of their type " + foreign.type() + ", which this server has no file for");
                continue;
            }
            if (minions.at(foreign.position()).isPresent()
                    || minions.facing(foreign.position()).isPresent()) {
                skipped++;
                continue;
            }
            place(foreign, type.get());
            written++;
        }
        return new MigrationReport(read.size(), written, skipped, dedupe(reasons), looked);
    }

    private void place(ForeignMinion foreign, MinionType type) {
        MinionId id = MinionId.fresh();
        Minion placed = Minion.placed(id, foreign.owner(), type.id(), foreign.position(), foreign.facing(), "default");
        int level = Math.min(Math.max(1, foreign.level()), type.levels().top());
        Minion minion = level > 1 ? placed.atLevel(level) : placed;
        Minion named = foreign.name()
                .filter(name -> !name.isBlank())
                .map(name -> minion.named(new MinionName(safeName(name))))
                .orElse(minion);
        Minion linked = foreign.linkedChest()
                .map(chest -> named.sendingTo(com.uxplima.minions.domain.Destination.CHEST, chest))
                .orElse(named);
        minions.save(linked);
        minions.assignScope(id, LimitScope.player(foreign.owner()));
        audit.record(AuditTrail.Kind.PLACE, id, foreign.owner(), "migrated from another plugin");
    }

    private Optional<MinionType> ours(String theirs) {
        String name = theirs.trim().toLowerCase(Locale.ROOT);
        if (name.endsWith("minion")) {
            name = name.substring(0, name.length() - "minion".length());
        }
        name = name.replace("_", "");
        if (name.isEmpty()) {
            return Optional.empty();
        }
        return types.get().byId(new MinionTypeId(name));
    }

    private static String safeName(String name) {
        String trimmed = name.strip();
        if (trimmed.isEmpty()) {
            return "migrated";
        }
        return trimmed.length() > MinionName.MAX_LENGTH ? trimmed.substring(0, MinionName.MAX_LENGTH) : trimmed;
    }

    private static List<String> dedupe(List<String> reasons) {
        return List.copyOf(new java.util.LinkedHashSet<>(reasons));
    }

    private static List<String> names(List<Path> paths) {
        List<String> names = new ArrayList<>(paths.size());
        for (Path path : paths) {
            names.add(path.toString());
        }
        return names;
    }
}
