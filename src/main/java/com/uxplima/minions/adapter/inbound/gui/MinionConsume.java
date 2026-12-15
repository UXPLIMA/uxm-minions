package com.uxplima.minions.adapter.inbound.gui;

import java.util.Comparator;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;

import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.minions.application.message.Keys;
import com.uxplima.minions.application.message.Tokens;
import com.uxplima.minions.application.port.MinionRepository;
import com.uxplima.minions.application.port.MinionView;
import com.uxplima.minions.application.upgrade.ConsumeMinion;
import com.uxplima.minions.domain.Minion;
import com.uxplima.minions.domain.MinionId;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

public final class MinionConsume {

    private final ConsumeMinion consume;

    private final MinionRepository minions;

    private final MinionView view;

    private final Messages messages;

    private final ClickLane lane;

    private final OutcomeMoments chimes;

    public MinionConsume(
            MenuBindings bindings,
            ConsumeMinion consume,
            MinionRepository minions,
            MinionView view,
            Messages messages,
            ClickLane lane,
            OutcomeMoments chimes) {
        this.consume = Objects.requireNonNull(consume, "consume");
        this.minions = Objects.requireNonNull(minions, "minions");
        this.view = Objects.requireNonNull(view, "view");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.lane = Objects.requireNonNull(lane, "lane");
        this.chimes = Objects.requireNonNull(chimes, "chimes");

        Objects.requireNonNull(bindings, "bindings");
        bindings.action("minions:consume", this::button);
    }

    public void run(Player owner, MinionId eaten, MinionId into) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(eaten, "eaten");
        Objects.requireNonNull(into, "into");
        lane.offThread(owner, () -> consume.consume(eaten, into), result -> answer(owner, into, result));
    }

    private void button(MenuActionContext context) {
        Player owner = context.player();
        MinionId into = subjectOf(context);
        lane.offThread(
                owner,
                () -> eatenFor(into),
                eaten -> eaten.ifPresentOrElse(
                        food -> run(owner, food, into), () -> say(owner, Keys.CONSUME_NO_CANDIDATE)));
    }

    private Optional<MinionId> eatenFor(MinionId into) {
        Optional<Minion> target = minions.byId(into);
        if (target.isEmpty()) {
            return Optional.empty();
        }
        Minion minion = target.get();
        return minions.ownedBy(minion.owner()).stream()
                .filter(other -> !other.id().equals(minion.id()))
                .filter(other -> other.type().equals(minion.type()))
                .filter(other -> other.level() == minion.level())
                .min(Comparator.comparingLong(Minion::actionsPerformed))
                .map(Minion::id);
    }

    private void answer(Player owner, MinionId into, ConsumeMinion.Result result) {
        switch (result) {
            case ConsumeMinion.Result.Upgraded raised -> {
                view.refresh(raised.into());
                say(owner, Keys.CONSUMED, Text.placeholder(Tokens.LEVEL, String.valueOf(raised.to())));
            }
            case ConsumeMinion.Result.SwitchedOff ignored -> say(owner, Keys.CONSUME_OFF);
            case ConsumeMinion.Result.WrongType ignored -> say(owner, Keys.CONSUME_WRONG_TYPE);
            case ConsumeMinion.Result.WrongLevel ignored -> say(owner, Keys.CONSUME_WRONG_LEVEL);
            case ConsumeMinion.Result.SameMinion ignored -> say(owner, Keys.CONSUME_SAME);
            case ConsumeMinion.Result.NotYours ignored -> say(owner, Keys.NOT_YOURS);
            case ConsumeMinion.Result.AtTop ignored -> say(owner, Keys.AT_TOP);
            case ConsumeMinion.Result.Unknown ignored ->
                say(owner, Keys.UNKNOWN_MINION, Text.placeholder("id", into.toString()));
        }
    }

    private static MinionId subjectOf(MenuActionContext context) {
        return context.context()
                .entry()
                .filter(Minion.class::isInstance)
                .map(Minion.class::cast)
                .map(Minion::id)
                .orElseGet(() -> context.context().subject(MinionId.class));
    }

    private void say(Player owner, Keys key, TagResolver... resolvers) {
        messages.send(owner, key, resolvers);
        chimes.forKey(owner, key);
    }
}
