package com.uxplima.minions.domain.skin;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public record Skins(Map<String, Skin> byId) {

    public static final String DEFAULT = "default";

    public Skins {
        Objects.requireNonNull(byId, "byId");
        Map<String, Skin> lower = new LinkedHashMap<>();
        byId.forEach((id, skin) -> lower.put(id.toLowerCase(Locale.ROOT), skin));
        byId = Collections.unmodifiableMap(lower);
    }

    public static Skins none() {
        return new Skins(Map.of());
    }

    public Optional<Skin> byId(String id) {
        Objects.requireNonNull(id, "id");
        return Optional.ofNullable(byId.get(id.toLowerCase(Locale.ROOT)));
    }

    public List<Skin> all() {
        return List.copyOf(byId.values());
    }
}
