package com.uxplima.minions.adapter.inbound.listener;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BooleanSupplier;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.inventory.EquipmentSlot;

import com.destroystokyo.paper.event.player.PlayerUseUnknownEntityEvent;
import com.uxplima.minions.adapter.inbound.gui.ClickLane;
import com.uxplima.minions.adapter.inbound.gui.MinionMenu;
import com.uxplima.minions.adapter.outbound.render.PacketMinionView;
import com.uxplima.minions.application.message.Keys;
import com.uxplima.minions.application.port.Claims;
import com.uxplima.minions.application.port.MinionRepository;
import com.uxplima.minions.application.port.TrustList;
import com.uxplima.minions.domain.Minion;
import com.uxplima.minions.domain.MinionId;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

public final class MinionClickListener implements Listener {

    private sealed interface Clicked {

        record MayOpen(MinionId minion) implements Clicked {}

        record NoSuchMinion(MinionId minion) implements Clicked {}

        record NotTheirs() implements Clicked {}
    }

    private final PacketMinionView view;

    private final MinionRepository minions;

    private final TrustList trust;

    private final MinionMenu menu;

    private final Messages messages;

    private final Claims claims;

    private final ClickLane lane;

    private final BooleanSupplier leaderBypass;

    public MinionClickListener(
            PacketMinionView view,
            MinionRepository minions,
            TrustList trust,
            MinionMenu menu,
            Messages messages,
            Claims claims,
            ClickLane lane,
            BooleanSupplier leaderBypass) {
        this.view = Objects.requireNonNull(view, "view");
        this.minions = Objects.requireNonNull(minions, "minions");
        this.trust = Objects.requireNonNull(trust, "trust");
        this.menu = Objects.requireNonNull(menu, "menu");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.claims = Objects.requireNonNull(claims, "claims");
        this.lane = Objects.requireNonNull(lane, "lane");
        this.leaderBypass = Objects.requireNonNull(leaderBypass, "leaderBypass");
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onUse(PlayerUseUnknownEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Optional<MinionId> clicked = view.minionOf(event.getEntityId());
        if (clicked.isEmpty()) {
            return;
        }
        Player player = event.getPlayer();
        MinionId minion = clicked.get();
        lane.offThread(player, () -> look(minion, player.getUniqueId()), found -> answer(player, found));
    }

    private Clicked look(MinionId id, UUID player) {
        Optional<Minion> found = minions.byId(id);
        if (found.isEmpty()) {
            return new Clicked.NoSuchMinion(id);
        }
        return mayOpen(found.get(), player) ? new Clicked.MayOpen(id) : new Clicked.NotTheirs();
    }

    private void answer(Player player, Clicked found) {
        switch (found) {
            case Clicked.MayOpen open -> menu.openPanel(player, open.minion());
            case Clicked.NoSuchMinion none ->
                messages.send(
                        player,
                        Keys.UNKNOWN_MINION,
                        Text.placeholder("id", none.minion().toString()));
            case Clicked.NotTheirs ignored -> messages.send(player, Keys.NOT_YOURS);
        }
    }

    private boolean mayOpen(Minion minion, UUID player) {
        if (minion.owner().equals(player) || trust.isTrusted(minion.id(), player)) {
            return true;
        }
        return leaderBypass.getAsBoolean() && claims.isLeaderAt(player, minion.position());
    }
}
