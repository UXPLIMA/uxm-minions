package com.uxplima.minions.api;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

public final class MinionJobs {

    private static final Pattern ID = Pattern.compile("^[a-z0-9_-]{1,32}:[a-z0-9_/-]{1,48}$");

    private final Map<String, MinionJobProvider> providers = new ConcurrentHashMap<>();

    public static boolean isCustomId(String id) {
        Objects.requireNonNull(id, "id");
        return ID.matcher(id.trim().toLowerCase(Locale.ROOT)).matches();
    }

    public void register(MinionJobProvider provider) {
        Objects.requireNonNull(provider, "provider");
        String id = normalised(provider.id());
        if (!isCustomId(id)) {
            throw new IllegalArgumentException(
                    "a custom job id is namespaced, as your-plugin:harvester, got: " + provider.id());
        }
        MinionJobProvider held = providers.putIfAbsent(id, provider);
        if (held != null && held != provider) {
            throw new IllegalStateException("a job is already registered under " + id);
        }
    }

    public void unregister(String id) {
        Objects.requireNonNull(id, "id");
        providers.remove(normalised(id));
    }

    public Optional<MinionJobProvider> byId(String id) {
        Objects.requireNonNull(id, "id");
        return Optional.ofNullable(providers.get(normalised(id)));
    }

    public Collection<String> ids() {
        return List.copyOf(providers.keySet());
    }

    private static String normalised(String id) {
        return id.trim().toLowerCase(Locale.ROOT);
    }
}
