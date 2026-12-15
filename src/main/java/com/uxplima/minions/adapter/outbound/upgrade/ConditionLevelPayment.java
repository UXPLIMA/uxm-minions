package com.uxplima.minions.adapter.outbound.upgrade;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;

import com.uxplima.minions.adapter.outbound.Words;
import com.uxplima.minions.application.port.LevelPayment;
import com.uxplima.minions.domain.Minion;
import com.uxplima.minions.domain.upgrade.LevelBlocks;
import com.uxplima.minions.domain.upgrade.Requirement;
import com.uxplima.uxmlib.condition.Condition;
import com.uxplima.uxmlib.condition.ConditionList;
import com.uxplima.uxmlib.condition.ConditionRequest;
import com.uxplima.uxmlib.condition.FailurePolicy;
import com.uxplima.uxmlib.condition.ItemCondition;
import com.uxplima.uxmlib.condition.ItemStore;
import com.uxplima.uxmlib.condition.MoneyCondition;
import com.uxplima.uxmlib.condition.OperandResolver;
import com.uxplima.uxmlib.condition.PlaceholderCondition;
import com.uxplima.uxmlib.condition.Wallet;
import com.uxplima.uxmlib.condition.action.ActionContext;
import com.uxplima.uxmlib.condition.action.ActionCostException;
import com.uxplima.uxmlib.condition.action.ActionList;
import com.uxplima.uxmlib.condition.action.CommandSink;
import com.uxplima.uxmlib.content.Operands;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.style.Styler;

public final class ConditionLevelPayment implements LevelPayment {

    public static final String ACTIONS_TOKEN = "%minion_actions%";

    public static final String LEVEL_TOKEN = "%minion_level%";

    private final Server server;

    private final Wallet wallet;

    private final ItemStore items;

    private final Words words;

    private final Map<LevelBlocks, ActionList> parsed = new ConcurrentHashMap<>();

    private final Scheduler scheduler;
    private final Styler styler;

    public ConditionLevelPayment(
            Server server, Scheduler scheduler, Wallet wallet, ItemStore items, Words words, Styler styler) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.wallet = Objects.requireNonNull(wallet, "wallet");
        this.items = Objects.requireNonNull(items, "items");
        this.words = Objects.requireNonNull(words, "words");
        this.styler = Objects.requireNonNull(styler, "styler");
    }

    @Override
    public Check check(Minion minion, LevelBlocks blocks) {
        Objects.requireNonNull(minion, "minion");
        Objects.requireNonNull(blocks, "blocks");
        Player owner = server.getPlayer(minion.owner());
        if (owner == null) {
            return new Check.NoPlayer();
        }

        for (Requirement entry : blocks.requirements()) {
            ConditionList one = ConditionList.builder()
                    .add(conditionOf(entry, owner), FailurePolicy.SEND_MESSAGE, messageOf(owner, entry))
                    .build();
            if (!one.test(requestFor(minion, owner))) {
                return new Check.Missing(entry.message());
            }
        }
        return new Check.Met();
    }

    @Override
    public Optional<String> payAndReward(Minion minion, LevelBlocks blocks) {
        Objects.requireNonNull(minion, "minion");
        Objects.requireNonNull(blocks, "blocks");
        Player owner = server.getPlayer(minion.owner());
        if (owner == null) {
            return Optional.of("owner-offline");
        }
        ActionList actions = parsed.computeIfAbsent(blocks, block -> ActionList.parse(block.rewards()));
        ActionContext context = contextFor(minion, owner);
        try {
            actions.run(context);
        } catch (ActionCostException unpaid) {
            String reason = unpaid.getMessage();
            return Optional.of(reason == null ? "cost-refused" : reason);
        }
        return Optional.empty();
    }

    @Override
    public List<String> describe(Minion minion, LevelBlocks blocks) {
        Objects.requireNonNull(minion, "minion");
        Objects.requireNonNull(blocks, "blocks");
        Player owner = server.getPlayer(minion.owner());
        List<String> lines = new ArrayList<>(blocks.requirements().size());
        for (Requirement entry : blocks.requirements()) {
            lines.add(
                    owner == null
                            ? entry.message()
                            : words.of(
                                    owner,
                                    entry.message(),
                                    com.uxplima.uxmlib.text.Text.placeholder("needs", needs(entry))));
        }
        return lines;
    }

    static String needs(Requirement entry) {
        return switch (entry) {
            case Requirement.Money money -> amountIn(money.expression());
            case Requirement.Item item -> {
                java.util.regex.Matcher found = ITEM.matcher(item.expression().strip());
                yield found.matches() ? found.group(3) + " " + readable(found.group(1)) : item.expression();
            }
            default -> "";
        };
    }

    private static final java.util.regex.Pattern ITEM =
            java.util.regex.Pattern.compile("([A-Za-z0-9_:]+)\\s*(>=|>|==|=)\\s*(\\d+)");

    private static final java.util.regex.Pattern AMOUNT = java.util.regex.Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*$");

    private static String amountIn(String expression) {
        java.util.regex.Matcher found = AMOUNT.matcher(expression.strip());
        if (!found.find()) {
            return expression;
        }
        java.math.BigDecimal amount = new java.math.BigDecimal(found.group(1));
        return amount.scale() <= 0 || amount.stripTrailingZeros().scale() <= 0
                ? com.uxplima.uxmlib.common.Numbers.grouped(amount.longValue())
                : amount.toPlainString();
    }

    private static String readable(String material) {
        String name = material.contains(":") ? material.substring(material.indexOf(':') + 1) : material;
        StringBuilder out = new StringBuilder();
        for (String part : name.toLowerCase(java.util.Locale.ROOT).split("_", -1)) {
            if (part.isEmpty()) {
                continue;
            }
            if (out.length() > 0) {
                out.append(' ');
            }
            out.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return out.toString();
    }

    private Condition conditionOf(Requirement entry, Player owner) {
        return switch (entry) {
            case Requirement.Money money -> MoneyCondition.parse(money.expression());
            case Requirement.Item item -> ItemCondition.parse(item.expression());
            case Requirement.Placeholder placeholder -> PlaceholderCondition.parse(placeholder.expression());
            case Requirement.Permission permission -> request -> owner.hasPermission(permission.node());
            case Requirement.Actions actions -> actionCounter(actions.expression());
        };
    }

    private static Condition actionCounter(String expression) {
        return PlaceholderCondition.parse(ACTIONS_TOKEN + " " + expression.strip());
    }

    private ConditionRequest requestFor(Minion minion, Player owner) {
        return ConditionRequest.builder(resolverFor(minion))
                .player(owner)
                .actor(minion)
                .wallet(wallet)
                .itemStore(items)
                .build();
    }

    private ActionContext contextFor(Minion minion, Player owner) {
        return ActionContext.builder(resolverFor(minion))
                .style(line -> styler.tokens(line, words.localeOf(owner)))
                .words(path -> words.coloured(owner, "@" + path))
                .perReader(
                        (each, path) -> words.coloured(each instanceof Player one ? one : owner, "@" + path),
                        (each, line) -> styler.tokens(line, words.localeOf(each instanceof Player one ? one : owner)))
                .player(owner)
                .wallet(wallet)
                .itemStore(items)
                .broadcast(Audience.empty())
                .consoleSink(CommandSink.noop())
                .barShown((reader, bar) -> {})
                .playerSink(CommandSink.noop())
                .later(takesTheBarDown(owner))
                .build();
    }

    private OperandResolver resolverFor(Minion minion) {
        return (player, template) -> {
            String filled = template.replace(ACTIONS_TOKEN, String.valueOf(minion.actionsPerformed()))
                    .replace(LEVEL_TOKEN, String.valueOf(minion.level()));
            return Operands.standard().resolve(player, filled);
        };
    }

    private Component messageOf(Player owner, Requirement entry) {
        return Component.text(words.of(owner, entry.message()));
    }

    private BiConsumer<Duration, Runnable> takesTheBarDown(Player subject) {
        return (delay, what) -> scheduler.entityLater(subject, delay, what);
    }
}
