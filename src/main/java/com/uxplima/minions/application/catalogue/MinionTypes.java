package com.uxplima.minions.application.catalogue;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.minions.domain.MinionType;
import com.uxplima.minions.domain.MinionTypeId;

public final class MinionTypes {

    private final Map<MinionTypeId, MinionType> byId;

    public MinionTypes(List<MinionType> types) {
        Objects.requireNonNull(types, "types");
        Map<MinionTypeId, MinionType> built = new LinkedHashMap<>();
        for (MinionType type : types) {
            MinionType clash = built.put(type.id(), type);
            if (clash != null) {
                throw new IllegalArgumentException("two type files define " + type.id());
            }
        }
        this.byId = Collections.unmodifiableMap(built);
    }

    public static MinionTypes empty() {
        return new MinionTypes(List.of());
    }

    public Optional<MinionType> byId(MinionTypeId id) {
        Objects.requireNonNull(id, "id");
        return Optional.ofNullable(byId.get(id));
    }

    public List<MinionType> all() {
        return List.copyOf(byId.values());
    }

    public int size() {
        return byId.size();
    }
}
