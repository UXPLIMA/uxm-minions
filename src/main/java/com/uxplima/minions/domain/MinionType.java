package com.uxplima.minions.domain;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import com.uxplima.minions.domain.experience.ExperienceOverride;

public record MinionType(
        MinionTypeId id,
        MinionJob job,
        Map<Locale, String> displayNames,
        String icon,
        int actionIntervalTicks,
        Set<String> blacklist,
        Set<String> targets,
        List<LootEntry> loot,
        LevelCurve levels,
        ExperienceOverride experience,
        String customJob,
        List<String> effects) {

    public MinionType {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(job, "job");
        displayNames =
                Collections.unmodifiableMap(new LinkedHashMap<>(Objects.requireNonNull(displayNames, "displayNames")));
        if (displayNames.isEmpty()) {
            throw new IllegalArgumentException("a type carries a display name in at least one language: " + id);
        }
        Objects.requireNonNull(icon, "icon");
        if (icon.isBlank()) {
            throw new IllegalArgumentException("a type carries an icon: " + id);
        }
        if (actionIntervalTicks < 1) {
            throw new IllegalArgumentException("action-interval must be at least 1 tick, got: " + actionIntervalTicks);
        }
        blacklist = Set.copyOf(Objects.requireNonNull(blacklist, "blacklist"));
        targets = Set.copyOf(Objects.requireNonNull(targets, "targets"));
        loot = List.copyOf(Objects.requireNonNull(loot, "loot"));
        Objects.requireNonNull(levels, "levels");
        Objects.requireNonNull(experience, "experience");
        customJob = customJob.trim().toLowerCase(Locale.ROOT);
        if (job == MinionJob.CUSTOM && customJob.isBlank()) {
            throw new IllegalArgumentException("a custom job names the plugin that implements it: " + id);
        }
        if (job != MinionJob.CUSTOM && !customJob.isBlank()) {
            throw new IllegalArgumentException("only a custom job carries a job id: " + id);
        }
        effects = List.copyOf(Objects.requireNonNull(effects, "effects"));
        if (job == MinionJob.HEALER && effects.isEmpty()) {
            throw new IllegalArgumentException("a healer with no effects does nothing at all: " + id);
        }
    }

    public MinionType(
            MinionTypeId id,
            MinionJob job,
            Map<Locale, String> displayNames,
            String icon,
            int actionIntervalTicks,
            Set<String> blacklist,
            Set<String> targets,
            List<LootEntry> loot,
            LevelCurve levels,
            ExperienceOverride experience,
            String customJob) {
        this(
                id,
                job,
                displayNames,
                icon,
                actionIntervalTicks,
                blacklist,
                targets,
                loot,
                levels,
                experience,
                customJob,
                List.of());
    }

    public MinionType(
            MinionTypeId id,
            MinionJob job,
            Map<Locale, String> displayNames,
            String icon,
            int actionIntervalTicks,
            Set<String> blacklist,
            Set<String> targets,
            List<LootEntry> loot,
            LevelCurve levels,
            ExperienceOverride experience) {
        this(id, job, displayNames, icon, actionIntervalTicks, blacklist, targets, loot, levels, experience, "");
    }

    public MinionType(
            MinionTypeId id,
            MinionJob job,
            Map<Locale, String> displayNames,
            String icon,
            int actionIntervalTicks,
            Set<String> blacklist,
            Set<String> targets,
            List<LootEntry> loot,
            LevelCurve levels) {
        this(
                id,
                job,
                displayNames,
                icon,
                actionIntervalTicks,
                blacklist,
                targets,
                loot,
                levels,
                ExperienceOverride.none(),
                "");
    }

    public String displayName(Locale locale, Locale fallback) {
        Objects.requireNonNull(locale, "locale");
        Objects.requireNonNull(fallback, "fallback");
        return firstOf(locale)
                .or(() -> firstOf(fallback))
                .orElseGet(() -> displayNames.values().iterator().next());
    }

    private Optional<String> firstOf(Locale locale) {
        String exact = displayNames.get(locale);
        if (exact != null) {
            return Optional.of(exact);
        }
        for (Map.Entry<Locale, String> entry : displayNames.entrySet()) {
            if (entry.getKey().getLanguage().equals(locale.getLanguage())) {
                return Optional.of(entry.getValue());
            }
        }
        return Optional.empty();
    }

    public boolean isBlacklisted(String material) {
        Objects.requireNonNull(material, "material");
        return blacklist.contains(material.toUpperCase(Locale.ROOT));
    }

    public boolean targets(String material) {
        Objects.requireNonNull(material, "material");
        String upper = material.toUpperCase(Locale.ROOT);
        if (isBlacklisted(upper)) {
            return false;
        }
        return targets.isEmpty() || targets.contains(upper);
    }

    public List<LootEntry> drawableLoot() {
        return loot.stream().filter(entry -> targets(entry.material())).toList();
    }

    public boolean hasDrawableLoot() {
        return !drawableLoot().isEmpty();
    }

    public boolean hasLootTable() {
        return !loot.isEmpty();
    }
}
