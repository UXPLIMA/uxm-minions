package com.uxplima.minions.domain.limit;

import java.util.Objects;

import com.uxplima.minions.domain.MinionTypeId;

public final class PlacementLimits {

    private PlacementLimits() {}

    public static LimitDecision check(LimitRequest request) {
        Objects.requireNonNull(request, "request");
        if (request.bypass()) {
            return new LimitDecision.Allowed();
        }
        LimitSettings settings = request.settings();
        if (!settings.allowsWorld(request.world())) {
            return new LimitDecision.WorldNotAllowed(request.world());
        }
        int total = Math.addExact(settings.perScope(), request.grantedSlots());
        if (request.placedInScope() >= total) {
            return new LimitDecision.OverTotal(total, request.placedInScope());
        }
        int perType = settings.limitOf(request.type());
        if (request.placedOfType() >= perType) {
            return new LimitDecision.OverType(request.type(), perType, request.placedOfType());
        }
        if (request.placedInChunk() >= settings.perChunk()) {
            return new LimitDecision.OverChunkDensity(settings.perChunk(), request.placedInChunk());
        }
        return new LimitDecision.Allowed();
    }

    public record LimitRequest(
            LimitSettings settings,
            MinionTypeId type,
            String world,
            int placedInScope,
            int placedOfType,
            int placedInChunk,
            int grantedSlots,
            boolean bypass) {

        public LimitRequest {
            Objects.requireNonNull(settings, "settings");
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(world, "world");
            if (placedInScope < 0 || placedOfType < 0 || placedInChunk < 0) {
                throw new IllegalArgumentException("a count of placed minions is never negative");
            }
            if (grantedSlots < 0) {
                throw new IllegalArgumentException("a slot grant is never negative, got: " + grantedSlots);
            }
        }
    }
}
