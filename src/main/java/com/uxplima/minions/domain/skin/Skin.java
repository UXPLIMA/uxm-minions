package com.uxplima.minions.domain.skin;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.minions.domain.ArmourColour;

public record Skin(
        String id,
        Map<Locale, String> displayNames,
        String headSource,
        ArmourColour body,
        ArmourColour legs,
        ArmourColour boots,
        String heldItem,
        String permission) {

    public static final String OWNER_HEAD = "owner";

    public Skin {
        Objects.requireNonNull(id, "id");
        if (id.isBlank()) {
            throw new IllegalArgumentException("a skin carries an id");
        }
        displayNames =
                Collections.unmodifiableMap(new LinkedHashMap<>(Objects.requireNonNull(displayNames, "displayNames")));
        if (displayNames.isEmpty()) {
            throw new IllegalArgumentException("skin " + id + " carries a name in at least one language");
        }
        Objects.requireNonNull(headSource, "headSource");
        Objects.requireNonNull(body, "body");
        Objects.requireNonNull(legs, "legs");
        Objects.requireNonNull(boots, "boots");
        Objects.requireNonNull(heldItem, "heldItem");
        Objects.requireNonNull(permission, "permission");
    }

    public boolean isFree() {
        return permission.isBlank();
    }

    public boolean wearsTheOwnersFace() {
        return OWNER_HEAD.equalsIgnoreCase(headSource);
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
}
