package com.uxplima.minions.application.port;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.minions.domain.MinionId;

public interface GivenTools {

    record Given(String written, String material, Map<String, Integer> enchantments) {

        public Given {
            Objects.requireNonNull(written, "written");
            Objects.requireNonNull(material, "material");
            material = material.trim().toUpperCase(Locale.ROOT);
            enchantments = Map.copyOf(Objects.requireNonNull(enchantments, "enchantments"));
        }

        public static Given none() {
            return new Given("", "", Map.of());
        }

        public boolean isPresent() {
            return !written.isBlank() && !material.isBlank();
        }
    }

    Optional<Given> of(MinionId minion);

    void give(MinionId minion, Given tool);

    void take(MinionId minion);
}
