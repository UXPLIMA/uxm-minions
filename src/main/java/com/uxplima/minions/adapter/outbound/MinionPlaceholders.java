package com.uxplima.minions.adapter.outbound;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;

import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import com.uxplima.minions.adapter.inbound.gui.view.MenuSnapshots;
import com.uxplima.minions.adapter.inbound.gui.view.MinionSnapshot;
import com.uxplima.minions.application.catalogue.MinionTypes;
import com.uxplima.minions.application.work.MinionStatus;
import com.uxplima.minions.domain.Minion;
import com.uxplima.minions.domain.MinionId;
import com.uxplima.minions.domain.MinionName;
import com.uxplima.minions.domain.MinionTypeId;
import com.uxplima.minions.domain.limit.LimitSettings;
import com.uxplima.uxmlib.hook.placeholder.PlaceholderProvider;
import com.uxplima.uxmlib.text.message.MessageKey;
import com.uxplima.uxmlib.text.message.Messages;
import org.jspecify.annotations.Nullable;

public final class MinionPlaceholders implements PlaceholderProvider {

    public static final String IDENTIFIER = "uxmminions";

    private static final String NOTHING = "";

    private final OwnerFacts owners;

    private final MenuSnapshots snapshots;

    private final Supplier<MinionTypes> types;

    private final MinionStatus status;

    private final Supplier<LimitSettings> limits;

    private final Messages messages;

    public MinionPlaceholders(
            OwnerFacts owners,
            MenuSnapshots snapshots,
            Supplier<MinionTypes> types,
            MinionStatus status,
            Supplier<LimitSettings> limits,
            Messages messages) {
        this.owners = Objects.requireNonNull(owners, "owners");
        this.snapshots = Objects.requireNonNull(snapshots, "snapshots");
        this.types = Objects.requireNonNull(types, "types");
        this.status = Objects.requireNonNull(status, "status");
        this.limits = Objects.requireNonNull(limits, "limits");
        this.messages = Objects.requireNonNull(messages, "messages");
    }

    @Override
    public @Nullable String onRequest(@Nullable OfflinePlayer player, String parameter) {
        if (player == null) {
            return null;
        }
        String asked = parameter.toLowerCase(Locale.ROOT);
        if (asked.startsWith("minion_")) {
            return perMinion(readerFor(player), asked.substring("minion_".length()));
        }
        return perPlayer(player.getUniqueId(), asked);
    }

    private @Nullable String perPlayer(UUID player, String asked) {
        LimitSettings settings = limits.get();
        Optional<OwnerSnapshot> facts = owners.of(player);
        if (asked.startsWith("placed_")) {
            return typeOf(asked.substring("placed_".length()))
                    .map(type -> facts.map(known -> String.valueOf(known.placedOf(type)))
                            .orElse(NOTHING))
                    .orElse(null);
        }
        if (asked.startsWith("limit_")) {
            return typeOf(asked.substring("limit_".length()))
                    .map(type -> String.valueOf(settings.limitOf(type)))
                    .orElse(null);
        }
        return switch (asked) {
            case "placed" -> known(facts, held -> String.valueOf(held.placed()));
            case "limit" -> known(facts, held -> String.valueOf(settings.perScope() + held.granted()));
            case "remaining" ->
                known(facts, held -> String.valueOf(Math.max(0, settings.perScope() + held.granted() - held.placed())));
            case "earned" -> known(facts, held -> String.valueOf(held.earned()));
            default -> null;
        };
    }

    private @Nullable String perMinion(Audience reader, String asked) {
        int split = asked.lastIndexOf('_');
        if (split <= 0) {
            return null;
        }
        Optional<MinionId> id = idOf(asked.substring(0, split));
        if (id.isEmpty()) {
            return NOTHING;
        }
        String field = asked.substring(split + 1);
        return switch (field) {
            case "working" -> String.valueOf(status.of(id.get()).works());
            case "why" ->
                PlainTextComponentSerializer.plainText()
                        .serialize(
                                messages.render(reader, MessageKey.of("minion.status." + status.pathOf(id.get()), "")));
            default -> ofSnapshot(id.get(), field);
        };
    }

    private @Nullable String ofSnapshot(MinionId id, String field) {
        Optional<MinionSnapshot> snapshot = snapshots.of(id);
        if (snapshot.isEmpty()) {
            return NOTHING;
        }
        Minion minion = snapshot.get().minion();
        return switch (field) {
            case "type" -> minion.type().value();
            case "level" -> String.valueOf(minion.level());
            case "name" -> minion.name().map(MinionName::value).orElse(NOTHING);
            case "world" -> minion.position().world();
            case "facing" -> minion.facing().id();
            case "fuel" -> String.valueOf(minion.fuel().remainingActions());
            case "actions" -> String.valueOf(minion.actionsPerformed());
            case "stock" -> String.valueOf(snapshot.get().stock().totalItems());
            case "capacity" -> String.valueOf(capacityOf(minion));
            case "destination" -> minion.destination().id();
            case "earnings" -> String.valueOf(snapshot.get().earnings());
            default -> null;
        };
    }

    private static String known(Optional<OwnerSnapshot> facts, Function<OwnerSnapshot, String> value) {
        return facts.map(value).orElse(NOTHING);
    }

    private static Audience readerFor(OfflinePlayer player) {
        Player online = player.getPlayer();
        return online == null ? Audience.empty() : online;
    }

    private int capacityOf(Minion minion) {
        return types.get()
                .byId(minion.type())
                .map(type -> type.levels()
                        .at(Math.min(minion.level(), type.levels().top()))
                        .storageSlots())
                .orElse(1);
    }

    private static Optional<MinionTypeId> typeOf(String written) {
        try {
            return Optional.of(new MinionTypeId(written));
        } catch (IllegalArgumentException notAType) {
            return Optional.empty();
        }
    }

    private static Optional<MinionId> idOf(String written) {
        try {
            return Optional.of(MinionId.parse(written));
        } catch (IllegalArgumentException notAnIdentity) {
            return Optional.empty();
        }
    }
}
