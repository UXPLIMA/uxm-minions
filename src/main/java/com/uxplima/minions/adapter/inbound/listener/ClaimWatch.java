package com.uxplima.minions.adapter.inbound.listener;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.minions.adapter.outbound.MinionItems;
import com.uxplima.minions.adapter.outbound.render.PacketMinionView;
import com.uxplima.minions.application.catalogue.MinionTypes;
import com.uxplima.minions.application.message.Keys;
import com.uxplima.minions.application.port.AuditTrail;
import com.uxplima.minions.application.port.Claims;
import com.uxplima.minions.application.port.MinionRepository;
import com.uxplima.minions.domain.Minion;
import com.uxplima.minions.domain.MinionType;
import com.uxplima.minions.domain.limit.LimitScope;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.message.Messages;

public final class ClaimWatch {

    private final MinionRepository minions;

    private final Supplier<MinionTypes> types;

    private final Claims claims;

    private final PacketMinionView view;

    private final MinionItems items;

    private final AuditTrail audit;

    private final Messages messages;

    private final Server server;

    private final Scheduler scheduler;

    private final BooleanSupplier refund;

    public ClaimWatch(
            MinionRepository minions,
            Supplier<MinionTypes> types,
            Claims claims,
            PacketMinionView view,
            MinionItems items,
            AuditTrail audit,
            Messages messages,
            Server server,
            Scheduler scheduler,
            BooleanSupplier refund) {
        this.minions = Objects.requireNonNull(minions, "minions");
        this.types = Objects.requireNonNull(types, "types");
        this.claims = Objects.requireNonNull(claims, "claims");
        this.view = Objects.requireNonNull(view, "view");
        this.items = Objects.requireNonNull(items, "items");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.refund = Objects.requireNonNull(refund, "refund");
    }

    public void sweep() {
        if (!claims.installed()) {
            return;
        }
        scheduler.global(() -> {
            List<Player> owners = List.copyOf(server.getOnlinePlayers());
            scheduler.async(() -> visit(owners));
        });
    }

    private void visit(List<Player> owners) {
        for (Player owner : owners) {
            for (Minion minion : minions.ownedBy(owner.getUniqueId())) {
                if (landIsLost(minion)) {
                    settle(minion, owner);
                }
            }
        }
    }

    private boolean landIsLost(Minion minion) {
        Optional<LimitScope> placedIn = minions.scopeOf(minion.id());
        if (placedIn.isEmpty() || placedIn.get().kind() != LimitScope.Kind.ISLAND) {
            return false;
        }
        return !placedIn.get().id().equals(claims.claimAt(minion.position()).orElse(""));
    }

    private void settle(Minion minion, Player owner) {
        Optional<MinionType> type = types.get().byId(minion.type());
        boolean handBack = refund.getAsBoolean() && type.isPresent();
        if (handBack) {
            minions.putAway(minion);
        } else {
            minions.remove(minion.id());
        }
        view.forget(minion.id());
        audit.record(
                AuditTrail.Kind.BREAK,
                minion.id(),
                owner.getUniqueId(),
                handBack ? "returned: the claim under it is gone" : "removed: the claim under it is gone");
        if (!handBack) {
            messages.send(owner, Keys.CLAIM_REMOVED);
            return;
        }
        MinionType found = type.orElseThrow();
        scheduler.entity(owner, () -> {
            owner.getInventory().addItem(items.of(owner, found, minion.id()));
            messages.send(owner, Keys.CLAIM_LOST);
        });
    }
}
