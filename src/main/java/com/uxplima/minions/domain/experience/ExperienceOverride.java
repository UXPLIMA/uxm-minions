package com.uxplima.minions.domain.experience;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

public record ExperienceOverride(
        @Nullable Boolean enabled, @Nullable Integer perAction, Map<String, Integer> perMaterial) {

    private static final ExperienceOverride NONE = new ExperienceOverride(null, null, Map.of());

    public ExperienceOverride {
        if (perAction != null && perAction < 0) {
            throw new IllegalArgumentException("experience per action is never negative, got: " + perAction);
        }
        perMaterial = Map.copyOf(Objects.requireNonNull(perMaterial, "perMaterial"));
    }

    public static ExperienceOverride none() {
        return NONE;
    }

    public ExperienceRule appliedTo(ExperienceRule server) {
        Objects.requireNonNull(server, "server");
        Map<String, Integer> materials = new HashMap<>(server.perMaterial());
        perMaterial.forEach(
                (material, amount) -> materials.put(material.trim().toUpperCase(java.util.Locale.ROOT), amount));
        return new ExperienceRule(
                enabled == null ? server.enabled() : enabled,
                perAction == null ? server.perAction() : perAction,
                materials);
    }
}
