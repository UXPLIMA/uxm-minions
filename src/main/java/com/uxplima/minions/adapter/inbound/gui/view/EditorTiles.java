package com.uxplima.minions.adapter.inbound.gui.view;

import java.util.Locale;
import java.util.Objects;

import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;

import com.uxplima.minions.adapter.inbound.gui.TypeEditor;
import com.uxplima.minions.application.message.Keys;
import com.uxplima.minions.domain.MinionType;
import com.uxplima.uxmlib.gui.style.Lore;
import com.uxplima.uxmlib.gui.style.Tiles;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;

public final class EditorTiles {

    private static final String HEADER = "header";

    private static final String PLACEHOLDER_NAME = "editor_type";

    private static final String PLACEHOLDER_TILE = "tile_editor_type";

    private final Messages messages;

    private final Styler styler;

    public EditorTiles(MenuBindings bindings, Messages messages, Styler styler) {
        this.messages = Objects.requireNonNull(messages, "messages");
        this.styler = Objects.requireNonNull(styler, "styler");
        Objects.requireNonNull(bindings, "bindings");
        bindings.placeholder(PLACEHOLDER_NAME, this::name);
        bindings.placeholder(PLACEHOLDER_TILE, this::tile);
    }

    private String name(MenuContext context) {
        return row(context)
                .type()
                .displayName(messages.localeOf(context.viewer()), messages.localeOf(context.viewer()));
    }

    private String tile(MenuContext context) {
        Player viewer = context.viewer();
        MinionType type = row(context).type();
        Locale locale = messages.localeOf(viewer);
        Component title = Text.mini(styler.apply(type.displayName(locale, locale), locale));
        Component lore = Lore.of(styler.theme())
                .crumb(messages.render(viewer, Keys.MENU_EDITOR_CRUMB))
                .description(
                        messages.render(viewer, Keys.MENU_LORE_DESCRIPTION),
                        messages.render(viewer, Keys.MENU_EDITOR_DESCRIPTION))
                .details(messages.render(viewer, Keys.MENU_LORE_DETAILS))
                .row(
                        messages.render(viewer, Keys.MENU_EDITOR_ID_LABEL),
                        Text.mini(type.id().value()))
                .row(
                        messages.render(viewer, Keys.MENU_EDITOR_LEVELS_LABEL),
                        Text.mini(String.valueOf(type.levels().top())))
                .row(
                        messages.render(viewer, Keys.MENU_EDITOR_JOB_LABEL),
                        Text.mini(type.job().id()))
                .action(messages.render(viewer, Keys.MENU_EDITOR_ACTION_EDIT))
                .build();
        int slot = context.slot();
        return Text.serialize(
                slot < 0
                        ? Tiles.titled(styler.theme(), title, lore, HEADER)
                        : Tiles.titled(styler.theme(), title, lore, slot));
    }

    private static TypeEditor.Row row(MenuContext context) {
        return context.entry(TypeEditor.Row.class);
    }
}
