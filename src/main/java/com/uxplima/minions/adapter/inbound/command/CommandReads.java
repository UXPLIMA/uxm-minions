package com.uxplima.minions.adapter.inbound.command;

import java.util.Optional;
import java.util.function.Supplier;

import org.bukkit.entity.Player;

import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.minions.application.catalogue.MinionTypes;
import com.uxplima.minions.domain.Minion;
import com.uxplima.minions.domain.MinionId;
import com.uxplima.minions.domain.MinionType;
import com.uxplima.minions.domain.MinionTypeId;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.text.Text;

final class CommandReads {

    private CommandReads() {}

    static Optional<MinionId> parseId(String written) {
        try {
            return Optional.of(MinionId.parse(written));
        } catch (IllegalArgumentException notAnIdentity) {
            return Optional.empty();
        }
    }

    static Optional<MinionType> typeOf(Supplier<MinionTypes> types, String written) {
        try {
            return types.get().byId(new MinionTypeId(written));
        } catch (IllegalArgumentException notAType) {
            return Optional.empty();
        }
    }

    static TagResolver[] whereItStands(Minion minion) {
        return new TagResolver[] {
            Text.placeholder("id", minion.id().toString()),
            Text.placeholder("world", minion.position().world()),
            Text.placeholder("x", String.valueOf(minion.position().x())),
            Text.placeholder("y", String.valueOf(minion.position().y())),
            Text.placeholder("z", String.valueOf(minion.position().z()))
        };
    }

    static Player player(Sender sender) {
        if (sender.bukkit() instanceof Player player) {
            return player;
        }
        throw new IllegalStateException(
                "a player-only command reached a " + sender.bukkit().getClass());
    }
}
