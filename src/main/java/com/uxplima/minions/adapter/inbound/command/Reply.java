package com.uxplima.minions.adapter.inbound.command;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.minions.application.message.Keys;
import com.uxplima.uxmlib.text.message.Messages;

public final class Reply {

    private final List<Line> lines;

    private Reply(List<Line> lines) {
        this.lines = lines;
    }

    public static Reply of(Keys key, TagResolver... filled) {
        return Reply.nothing().and(key, filled);
    }

    public static Reply nothing() {
        return new Reply(List.of());
    }

    public Reply and(Keys key, TagResolver... filled) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(filled, "filled");
        List<Line> grown = new ArrayList<>(lines);
        grown.add(new Line(key, List.of(filled)));
        return new Reply(List.copyOf(grown));
    }

    public void sendTo(Messages messages, Audience reader) {
        Objects.requireNonNull(messages, "messages");
        Objects.requireNonNull(reader, "reader");
        for (Line line : lines) {
            messages.send(reader, line.key(), line.filled().toArray(TagResolver[]::new));
        }
    }

    private record Line(Keys key, List<TagResolver> filled) {}
}
