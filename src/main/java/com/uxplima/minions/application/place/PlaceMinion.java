package com.uxplima.minions.application.place;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import com.uxplima.minions.application.catalogue.MinionTypes;
import com.uxplima.minions.application.port.AuditTrail;
import com.uxplima.minions.application.port.Claims;
import com.uxplima.minions.application.port.MinionRepository;
import com.uxplima.minions.application.port.SlotGrants;
import com.uxplima.minions.domain.BlockPosition;
import com.uxplima.minions.domain.Facing;
import com.uxplima.minions.domain.Minion;
import com.uxplima.minions.domain.MinionId;
import com.uxplima.minions.domain.MinionTypeId;
import com.uxplima.minions.domain.limit.LimitDecision;
import com.uxplima.minions.domain.limit.LimitScope;
import com.uxplima.minions.domain.limit.LimitSettings;
import com.uxplima.minions.domain.limit.PlacementLimits;

public final class PlaceMinion {

    public sealed interface Result {

        record Placed(Minion minion) implements Result {}

        record OverLimit(LimitDecision decision) implements Result {}

        record NotYourLand() implements Result {}

        record Occupied() implements Result {}

        record BlockTaken(MinionId by) implements Result {}

        record UnknownType(MinionTypeId type) implements Result {}

        record DuplicateIdentity(MinionId id) implements Result {}
    }

    public record Request(
            MinionId id,
            UUID owner,
            MinionTypeId type,
            BlockPosition position,
            Facing facing,
            String skin,
            boolean bypassesLimits) {

        public Request {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(owner, "owner");
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(position, "position");
            Objects.requireNonNull(facing, "facing");
            Objects.requireNonNull(skin, "skin");
        }
    }

    private final MinionRepository minions;

    private final Supplier<MinionTypes> types;

    private final Claims claims;

    private final SlotGrants grants;

    private final AuditTrail audit;

    private final Supplier<LimitSettings> limits;

    private final Supplier<Boolean> respectBuildPermission;

    public PlaceMinion(
            MinionRepository minions,
            Supplier<MinionTypes> types,
            Claims claims,
            SlotGrants grants,
            AuditTrail audit,
            Supplier<LimitSettings> limits,
            Supplier<Boolean> respectBuildPermission) {
        this.minions = Objects.requireNonNull(minions, "minions");
        this.types = Objects.requireNonNull(types, "types");
        this.claims = Objects.requireNonNull(claims, "claims");
        this.grants = Objects.requireNonNull(grants, "grants");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.limits = Objects.requireNonNull(limits, "limits");
        this.respectBuildPermission = Objects.requireNonNull(respectBuildPermission, "respectBuildPermission");
    }

    public Result place(Request request) {
        Objects.requireNonNull(request, "request");
        Optional<Result> refused = refusalFor(request);
        if (refused.isPresent()) {
            return refused.get();
        }

        LimitScope scope = scopeOf(request.owner(), request.position());
        LimitDecision decision = PlacementLimits.check(new PlacementLimits.LimitRequest(
                limits.get(),
                request.type(),
                request.position().world(),
                minions.countInScope(scope),
                minions.countOwnedBy(request.owner(), request.type()),
                minions.countInChunk(request.position().chunk()),
                grants.grantedTo(request.owner()),
                request.bypassesLimits()));
        if (!decision.allowed()) {
            return new Result.OverLimit(decision);
        }

        Minion minion = standing(request);
        minions.save(minion);
        minions.assignScope(minion.id(), scope);
        audit.record(AuditTrail.Kind.PLACE, minion.id(), request.owner(), String.valueOf(request.position()));
        return new Result.Placed(minion);
    }

    private Optional<Result> refusalFor(Request request) {
        if (types.get().byId(request.type()).isEmpty()) {
            return Optional.of(new Result.UnknownType(request.type()));
        }
        if (minions.byId(request.id()).isPresent()) {
            audit.record(
                    AuditTrail.Kind.REFUSED_DUPLICATE,
                    request.id(),
                    request.owner(),
                    "second placement of a live id at " + request.position());
            return Optional.of(new Result.DuplicateIdentity(request.id()));
        }
        if (minions.at(request.position()).isPresent()) {
            return Optional.of(new Result.Occupied());
        }
        Optional<Minion> already = minions.facing(request.position().step(request.facing()));
        if (already.isPresent()) {
            return Optional.of(new Result.BlockTaken(already.get().id()));
        }
        if (respectBuildPermission.get() && !claims.mayBuild(request.owner(), request.position())) {
            return Optional.of(new Result.NotYourLand());
        }
        return Optional.empty();
    }

    private Minion standing(Request request) {
        return minions.takeOut(request.id())
                .map(kept -> kept.standingAt(request.position(), request.facing(), request.owner()))
                .orElseGet(() -> Minion.placed(
                        request.id(),
                        request.owner(),
                        request.type(),
                        request.position(),
                        request.facing(),
                        request.skin()));
    }

    public LimitScope scopeOf(UUID owner, BlockPosition position) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(position, "position");
        return claims.claimAt(position).map(LimitScope::island).orElseGet(() -> LimitScope.player(owner));
    }
}
