package com.uxplima.minions.adapter.inbound.command;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import com.uxplima.minions.adapter.outbound.store.SqlLedger;
import com.uxplima.minions.application.catalogue.MinionTypes;
import com.uxplima.minions.application.message.Keys;
import com.uxplima.minions.domain.MinionId;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

public final class EarningsReport {

    private final Messages messages;

    private final SqlLedger ledger;

    private final Supplier<MinionTypes> types;

    private final java.util.function.IntSupplier lines;

    public EarningsReport(Messages messages, SqlLedger ledger, Supplier<MinionTypes> types) {
        this(messages, ledger, types, () -> 10);
    }

    public EarningsReport(
            Messages messages, SqlLedger ledger, Supplier<MinionTypes> types, java.util.function.IntSupplier lines) {
        this.messages = Objects.requireNonNull(messages, "messages");
        this.ledger = Objects.requireNonNull(ledger, "ledger");
        this.types = Objects.requireNonNull(types, "types");
        this.lines = Objects.requireNonNull(lines, "lines");
    }

    public Reply forOwner(Audience reader, UUID owner) {
        List<SqlLedger.Earnings> earned = ledger.paidPerType(owner, Math.max(1, lines.getAsInt()));
        if (earned.isEmpty()) {
            return Reply.of(Keys.REPORT_EMPTY);
        }
        double total = 0.0;
        Reply report = Reply.of(Keys.REPORT_HEADER);
        for (SqlLedger.Earnings line : earned) {
            total += line.money();
            report = report.and(
                    Keys.REPORT_LINE,
                    Text.placeholder("type", nameOfType(reader, line)),
                    Text.placeholder("amount", money(line.money())));
        }
        return report.and(Keys.REPORT_TOTAL, Text.placeholder("amount", money(total)));
    }

    public Reply forMinion(MinionId minion) {
        return Reply.of(
                Keys.REPORT_MINION,
                Text.placeholder("id", minion.toString()),
                Text.placeholder("amount", money(ledger.totalPaidBy(minion))));
    }

    private String nameOfType(Audience reader, SqlLedger.Earnings line) {
        if (!line.isPlaced()) {
            return PlainTextComponentSerializer.plainText().serialize(messages.render(reader, Keys.REPORT_GONE));
        }
        return CommandReads.typeOf(types, line.type())
                .map(type -> type.displayName(messages.localeOf(reader), Locale.ENGLISH))
                .orElse(line.type());
    }

    private static String money(double amount) {
        return BigDecimal.valueOf(amount)
                .setScale(2, RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .toPlainString();
    }
}
