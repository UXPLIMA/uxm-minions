package com.uxplima.minions.adapter.inbound.command;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;

import com.uxplima.minions.adapter.inbound.gui.MinionConsume;
import com.uxplima.minions.adapter.inbound.gui.MinionMenu;
import com.uxplima.minions.adapter.outbound.PluginSettings;
import com.uxplima.minions.application.message.Keys;
import com.uxplima.minions.application.port.MinionRepository;
import com.uxplima.minions.application.port.TrustList;
import com.uxplima.minions.domain.Minion;
import com.uxplima.minions.domain.MinionId;
import com.uxplima.minions.domain.MinionName;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.PlayerNames;
import com.uxplima.uxmlib.command.annotation.SuggestUsing;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.language.LanguageChoices;
import com.uxplima.uxmlib.text.language.LanguageNames;
import com.uxplima.uxmlib.text.message.Messages;

@FromConfig(value = MinionsCommand.KEY, fallbackName = "minions", description = "Place and manage minions")
public final class MinionsCommand {

    public static final String KEY = "minions";

    private static final String CLEAR_THE_NAME = "-";

    private final PluginSettings settings;

    private final Messages messages;

    private final LanguageChoices choices;

    private final MinionMenu menu;

    private final MinionRepository minions;

    private final EarningsReport earnings;

    private final TrustList trust;

    private final MinionConsume consume;

    private final CommandLane lane;

    public MinionsCommand(
            PluginSettings settings,
            Messages messages,
            LanguageChoices choices,
            MinionMenu menu,
            MinionRepository minions,
            EarningsReport earnings,
            TrustList trust,
            MinionConsume consume,
            CommandLane lane) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.choices = Objects.requireNonNull(choices, "choices");
        this.menu = Objects.requireNonNull(menu, "menu");
        this.minions = Objects.requireNonNull(minions, "minions");
        this.earnings = Objects.requireNonNull(earnings, "earnings");
        this.trust = Objects.requireNonNull(trust, "trust");
        this.consume = Objects.requireNonNull(consume, "consume");
        this.lane = Objects.requireNonNull(lane, "lane");
    }

    @Subcommand("")
    public void root(Sender sender) {
        if (sender.bukkit() instanceof Player) {
            list(sender);
            return;
        }
        messages.send(sender.bukkit(), Keys.USAGE);
    }

    @FromConfig(value = "list", fallbackName = "list", description = "The player's own minions")
    @PlayerOnly
    public void list(Sender sender) {
        Player player = CommandReads.player(sender);
        lane.offThread(sender, () -> minions.ownedBy(player.getUniqueId()), owned -> showOwned(player, owned));
    }

    private void showOwned(Player player, List<Minion> owned) {
        if (owned.isEmpty()) {
            messages.send(player, Keys.NONE_PLACED);
            return;
        }
        if (!menu.exists()) {
            for (Minion minion : owned) {
                messages.send(player, Keys.ADMIN_FOUND, CommandReads.whereItStands(minion));
            }
            return;
        }
        menu.openList(player);
    }

    @FromConfig(
            value = "report",
            fallbackName = "report",
            description = "What this player's minions have paid them, out of the ledger")
    @PlayerOnly
    public void report(Sender sender) {
        Player player = CommandReads.player(sender);
        lane.reply(sender, () -> earnings.forOwner(player, player.getUniqueId()));
    }

    @FromConfig(value = "trust", fallbackName = "trust", description = "Let one more player use one of your minions")
    @PlayerOnly
    public void trust(Sender sender, @Arg("id") String id, @Arg("player") Player friend) {
        UUID owner = CommandReads.player(sender).getUniqueId();
        UUID other = friend.getUniqueId();
        String name = friend.getName();
        lane.reply(
                sender,
                () -> ofMine(owner, id, minion -> {
                    trust.trust(minion.id(), other);
                    return Reply.of(Keys.TRUSTED, Text.placeholder("player", name));
                }));
    }

    @FromConfig(value = "untrust", fallbackName = "untrust", description = "Take one player off a minion's trust list")
    @PlayerOnly
    public void untrust(Sender sender, @Arg("id") String id, @Arg("player") Player friend) {
        UUID owner = CommandReads.player(sender).getUniqueId();
        UUID other = friend.getUniqueId();
        String name = friend.getName();
        lane.reply(
                sender,
                () -> ofMine(owner, id, minion -> {
                    trust.untrust(minion.id(), other);
                    return Reply.of(Keys.UNTRUSTED, Text.placeholder("player", name));
                }));
    }

    @FromConfig(value = "name", fallbackName = "name", description = "Give one of your minions a name of your own")
    @PlayerOnly
    public void name(Sender sender, @Arg("id") String id, @Arg("name") String name) {
        UUID owner = CommandReads.player(sender).getUniqueId();
        lane.reply(sender, () -> ofMine(owner, id, minion -> rename(minion, name)));
    }

    private Reply rename(Minion minion, String name) {
        if (CLEAR_THE_NAME.equals(name.strip())) {
            minions.save(minion.named(null));
            return Reply.of(Keys.NAME_CLEARED);
        }
        Optional<MinionName> chosen = nameOf(name);
        if (chosen.isEmpty()) {
            return Reply.of(Keys.INVALID_NAME, Text.placeholder("most", String.valueOf(MinionName.MAX_LENGTH)));
        }
        minions.save(minion.named(chosen.get()));
        return Reply.of(Keys.NAMED, Text.placeholder("name", chosen.get().value()));
    }

    @FromConfig(
            value = "consume",
            fallbackName = "consume",
            description = "Feed one of your minions to another of the same type and level")
    @PlayerOnly
    public void consume(Sender sender, @Arg("eaten") String eaten, @Arg("into") String into) {
        Player owner = CommandReads.player(sender);
        lane.offThread(sender, () -> feedNow(owner.getUniqueId(), eaten, into), feed -> answerFeed(owner, feed));
    }

    private Feed feedNow(UUID owner, String eaten, String into) {
        Optional<Minion> food = CommandReads.parseId(eaten).flatMap(minions::byId);
        if (food.isEmpty()) {
            return new Feed.Refused(Reply.of(Keys.UNKNOWN_MINION, Text.placeholder("id", eaten)));
        }
        Optional<Minion> target = CommandReads.parseId(into).flatMap(minions::byId);
        if (target.isEmpty()) {
            return new Feed.Refused(Reply.of(Keys.UNKNOWN_MINION, Text.placeholder("id", into)));
        }
        if (!food.get().owner().equals(owner) || !target.get().owner().equals(owner)) {
            return new Feed.Refused(Reply.of(Keys.NOT_YOURS));
        }
        return new Feed.Ready(food.get().id(), target.get().id());
    }

    private void answerFeed(Player owner, Feed feed) {
        switch (feed) {
            case Feed.Ready ready -> consume.run(owner, ready.eaten(), ready.into());
            case Feed.Refused refused -> refused.reply().sendTo(messages, owner);
        }
    }

    private sealed interface Feed {

        record Ready(MinionId eaten, MinionId into) implements Feed {}

        record Refused(Reply reply) implements Feed {}
    }

    @FromConfig(
            value = "lang",
            fallbackName = "lang",
            description = "Say what language this player reads, and what else this server has")
    @PlayerOnly
    public void language(Sender sender) {
        Player player = CommandReads.player(sender);
        messages.send(
                player,
                Keys.LANGUAGE_CURRENT,
                Text.placeholder("language", LanguageNames.of(messages.localeOf(player))));
        messages.send(player, Keys.LANGUAGE_CHOICES, Text.component("languages", available(player)));
    }

    @FromConfig(
            value = "lang-set",
            fallbackName = "lang set",
            description = "Read this plugin in one language, whatever the client is set to")
    @PlayerOnly
    public void setLanguage(Sender sender, @Arg("language") @SuggestUsing(LanguageSuggestions.KEY) String language) {
        Player player = CommandReads.player(sender);
        if (refusedBecauseForced(player)) {
            return;
        }
        Optional<Locale> wanted = choices.parse(language);
        if (wanted.isEmpty()) {
            messages.send(
                    player,
                    Keys.LANGUAGE_UNKNOWN,
                    Text.placeholder("input", language),
                    Text.component("languages", available(player)));
            return;
        }
        Locale locale = wanted.get();
        if (locale.equals(messages.localeOf(player))) {
            messages.send(player, Keys.LANGUAGE_ALREADY, Text.placeholder("language", LanguageNames.of(locale)));
            return;
        }
        choices.choose(player.getUniqueId(), locale);
        messages.send(player, Keys.LANGUAGE_CHANGED, Text.placeholder("language", LanguageNames.of(locale)));
    }

    @FromConfig(
            value = "lang-reset",
            fallbackName = "lang reset",
            description = "Follow the client again, as a player who never chose anything does")
    @PlayerOnly
    public void resetLanguage(Sender sender) {
        Player player = CommandReads.player(sender);
        if (refusedBecauseForced(player)) {
            return;
        }
        choices.reset(player.getUniqueId());
        messages.send(player, Keys.LANGUAGE_RESET);
    }

    @FromConfig(
            value = "lang-set-player",
            fallbackName = "lang set-player",
            description = "Set the language another player reads")
    @Permission("uxmminions.admin.language")
    public void setLanguageOf(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerNames.KEY) String name,
            @Arg("language") @SuggestUsing(LanguageSuggestions.KEY) String language) {
        anotherPlayer().set(sender.bukkit(), name, language);
    }

    @FromConfig(
            value = "lang-reset-player",
            fallbackName = "lang reset-player",
            description = "Clear the language another player chose")
    @Permission("uxmminions.admin.language")
    public void resetLanguageOf(Sender sender, @Arg("player") @SuggestUsing(PlayerNames.KEY) String name) {
        anotherPlayer().reset(sender.bukkit(), name);
    }

    private LanguageOfAnotherPlayer anotherPlayer() {
        return new LanguageOfAnotherPlayer(
                messages, choices, () -> settings.current().language().forcedLocale());
    }

    private Reply ofMine(UUID owner, String id, Function<Minion, Reply> then) {
        Optional<Minion> found = CommandReads.parseId(id).flatMap(minions::byId);
        if (found.isEmpty()) {
            return Reply.of(Keys.UNKNOWN_MINION, Text.placeholder("id", id));
        }
        if (!found.get().owner().equals(owner)) {
            return Reply.of(Keys.NOT_YOURS);
        }
        return then.apply(found.get());
    }

    private static Optional<MinionName> nameOf(String written) {
        try {
            return Optional.of(new MinionName(written));
        } catch (IllegalArgumentException notAName) {
            return Optional.empty();
        }
    }

    private Component available(Player player) {
        Component separator = messages.render(player, Keys.LANGUAGE_SEPARATOR);
        return Component.join(
                JoinConfiguration.separator(separator),
                choices.available().stream()
                        .map(locale -> Component.text(LanguageNames.of(locale)))
                        .toList());
    }

    private boolean refusedBecauseForced(Player player) {
        Optional<Locale> forced = settings.current().language().forcedLocale();
        if (forced.isEmpty()) {
            return false;
        }
        messages.send(player, Keys.LANGUAGE_FORCED, Text.placeholder("language", LanguageNames.of(forced.get())));
        return true;
    }
}
