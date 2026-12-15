package com.uxplima.minions.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import com.uxplima.minions.adapter.outbound.config.TypeWriter;
import com.uxplima.minions.application.catalogue.MinionTypes;
import com.uxplima.minions.application.message.Keys;
import com.uxplima.minions.domain.MinionJob;
import com.uxplima.minions.domain.MinionType;
import com.uxplima.minions.domain.MinionTypeId;
import com.uxplima.uxmlib.gui.GuiText;
import com.uxplima.uxmlib.gui.input.InputRequest;
import com.uxplima.uxmlib.menu.EditorSpec;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.property.CatalogTextPrompt;
import com.uxplima.uxmlib.menu.property.EditableProperty;
import com.uxplima.uxmlib.menu.property.EnumProperty;
import com.uxplima.uxmlib.menu.property.ListProperty;
import com.uxplima.uxmlib.menu.property.ListPropertyLayout;
import com.uxplima.uxmlib.menu.property.ListPropertyText;
import com.uxplima.uxmlib.menu.property.NumberProperty;
import com.uxplima.uxmlib.menu.property.TextProperty;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;

public final class TypeEditor {

    public static final String MENU = "editor";

    private static final String INPUT_KEY = "editor.text-field";

    private static final String VALUE_LINE = Keys.MENU_EDITOR_VALUE.defaultTemplate();

    private static final String SOURCE_JOBS = "minions:editor-list";
    private static final String ACTION_PROPERTIES = "minions:editor-properties";
    private static final String ACTION_NEW = "minions:editor-new";

    public record Row(MinionType type) {}

    public record View(List<Row> rows) {

        public View {
            rows = List.copyOf(rows);
        }
    }

    private final Menus menus;
    private final Messages messages;
    private final Styler styler;
    private final java.util.function.Supplier<MinionTypes> catalogue;
    private final TypeWriter writer;
    private final CatalogTextPrompt prompt;
    private final GuiText guiWords;
    private final Path dataFolder;
    private final Runnable contentChanged;
    private final Scheduler scheduler;

    public TypeEditor(
            MenuBindings bindings,
            Menus menus,
            Messages messages,
            Styler styler,
            java.util.function.Supplier<MinionTypes> catalogue,
            TypeWriter writer,
            CatalogTextPrompt prompt,
            GuiText guiWords,
            Path dataFolder,
            Runnable contentChanged,
            Scheduler scheduler) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.styler = Objects.requireNonNull(styler, "styler");
        this.catalogue = Objects.requireNonNull(catalogue, "catalogue");
        this.writer = Objects.requireNonNull(writer, "writer");
        this.prompt = Objects.requireNonNull(prompt, "prompt");
        this.guiWords = Objects.requireNonNull(guiWords, "guiWords");
        this.dataFolder = Objects.requireNonNull(dataFolder, "dataFolder");
        this.contentChanged = Objects.requireNonNull(contentChanged, "contentChanged");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(bindings, "bindings");

        bindings.list(SOURCE_JOBS, context -> context.subject(View.class).rows());
        bindings.action(ACTION_PROPERTIES, context -> openProperties(context.player(), idOf(context)));
        bindings.action(ACTION_NEW, this::askForANewJob);
    }

    public void open(Player player) {
        Objects.requireNonNull(player, "player");
        scheduler.async(() -> {
            List<Row> rows = new ArrayList<>();
            for (MinionType type : catalogue.get().all()) {
                rows.add(new Row(type));
            }
            scheduler.entity(player, () -> menus.open(player, MENU, new View(rows)));
        });
    }

    public void openProperties(Player player, MinionTypeId id) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(id, "id");
        menus.openEditor(player, specFor(id), id);
    }

    private EditorSpec specFor(MinionTypeId id) {
        return EditorSpec.builder()
                .layout(EditorLayouts.typeEditor(dataFolder))
                .title((viewer, subject) -> Text.mini(styler.apply(
                        found(id)
                                .map(one -> one.displayName(messages.localeOf(viewer), messages.localeOf(viewer)))
                                .orElse(id.value()),
                        messages.localeOf(viewer))))
                .valueLore(VALUE_LINE)
                .blocks(
                        Keys.MENU_EDITOR_TYPE_CRUMB.path(),
                        Keys.MENU_LORE_DESCRIPTION.path(),
                        Keys.MENU_EDITOR_DESCRIPTION.path(),
                        Keys.MENU_LORE_DETAILS.path(),
                        Keys.MENU_EDITOR_ACTION.path())
                .backName(Keys.MENU_BUTTON_BACK.path())
                .properties(subject -> propertiesOf(id))
                .onBack(this::open)
                .onDelete(
                        Keys.MENU_EDITOR_DELETE.path(),
                        Keys.MENU_EDITOR_DELETE_CONFIRM.path(),
                        (viewer, subject) -> delete(viewer, id))
                .build();
    }

    private List<EditableProperty> propertiesOf(MinionTypeId id) {
        List<EditableProperty> properties = new ArrayList<>();
        properties.add(text(
                id,
                Keys.MENU_EDITOR_NAME,
                Material.NAME_TAG,
                "display-name.en",
                one -> one.displayName(Locale.ENGLISH, Locale.ENGLISH)));
        properties.add(pick(
                id,
                Keys.MENU_EDITOR_JOB,
                Material.IRON_PICKAXE,
                "job",
                jobIds(),
                one -> one.job().id()));
        properties.add(text(id, Keys.MENU_EDITOR_ICON, Material.ITEM_FRAME, "icon", MinionType::icon));
        properties.add(number(
                id,
                Keys.MENU_EDITOR_INTERVAL,
                Material.CLOCK,
                "action-interval",
                1,
                72_000,
                MinionType::actionIntervalTicks));
        properties.add(
                lines(id, Keys.MENU_EDITOR_TARGETS, Material.TARGET, "targets", one -> List.copyOf(one.targets())));
        properties.add(lines(
                id, Keys.MENU_EDITOR_BLACKLIST, Material.BARRIER, "blacklist", one -> List.copyOf(one.blacklist())));
        properties.add(lines(id, Keys.MENU_EDITOR_EFFECTS, Material.GOLDEN_APPLE, "effects", MinionType::effects));
        return List.copyOf(properties);
    }

    private static List<String> jobIds() {
        List<String> ids = new ArrayList<>();
        for (MinionJob job : MinionJob.values()) {
            if (job != MinionJob.CUSTOM) {
                ids.add(job.id());
            }
        }
        return List.copyOf(ids);
    }

    private TextProperty text(
            MinionTypeId id, Keys label, Material icon, String path, Function<MinionType, String> current) {
        return new TextProperty(
                INPUT_KEY,
                label.path(),
                label.path(),
                icon,
                () -> found(id).map(current).orElse(""),
                written -> Optional.of(written.strip()),
                written -> save(id, Map.of(path, written)),
                prompt,
                scheduler);
    }

    private NumberProperty number(
            MinionTypeId id,
            Keys label,
            Material icon,
            String path,
            long min,
            long max,
            java.util.function.ToLongFunction<MinionType> current) {
        return new NumberProperty(
                label.path(),
                icon,
                () -> found(id).map(current::applyAsLong).orElse(min),
                1,
                10,
                min,
                max,
                value -> save(id, Map.of(path, value)),
                scheduler);
    }

    private EnumProperty<String> pick(
            MinionTypeId id,
            Keys label,
            Material icon,
            String path,
            List<String> options,
            Function<MinionType, String> current) {
        List<String> choices = options.isEmpty() ? List.of("") : options;
        return new EnumProperty<>(
                label.path(),
                Keys.MENU_EDITOR_PICK.path(),
                icon,
                guiWords,
                choices,
                () -> found(id).map(current).orElse(choices.get(0)),
                (viewer, option) -> option,
                option -> save(id, Map.of(path, option)),
                pickerLayout().entryIcon(),
                pickerLayout().fillerIcon(),
                pickerLayout().entrySlots(),
                pickerLayout().rows(),
                scheduler);
    }

    private ListProperty lines(
            MinionTypeId id, Keys label, Material icon, String path, Function<MinionType, List<String>> current) {
        return new ListProperty(
                INPUT_KEY,
                label.path(),
                icon,
                guiWords,
                () -> styler.theme(),
                () -> found(id).map(current).orElse(List.of()),
                written -> save(id, Map.of(path, List.copyOf(written))),
                listText(),
                pickerLayout(),
                prompt,
                scheduler);
    }

    private ListPropertyLayout pickerLayout() {
        return EditorLayouts.listSubMenu(dataFolder);
    }

    private static ListPropertyText listText() {
        return new ListPropertyText(
                Keys.MENU_EDITOR_LIST_TITLE.path(),
                Keys.MENU_EDITOR_LIST_ENTRY.path(),
                Keys.MENU_EDITOR_LIST_HINTS.path(),
                Keys.MENU_EDITOR_LIST_ADD.path(),
                Keys.MENU_EDITOR_LIST_ADD_PROMPT.path(),
                Keys.MENU_EDITOR_LIST_EDIT_PROMPT.path(),
                Keys.MENU_EDITOR_LIST_REMOVE_CONFIRM.path(),
                Keys.MENU_BUTTON_BACK.path(),
                Keys.MENU_EDITOR_LIST_EMPTY.path(),
                Keys.MENU_EDITOR_ACTION_LIST.path());
    }

    private void save(MinionTypeId id, Map<String, Object> values) {
        if (writer.write(id, values)) {
            contentChanged.run();
        }
    }

    private void askForANewJob(MenuActionContext context) {
        Player player = context.player();
        prompt.prompt(
                player,
                InputRequest.of(INPUT_KEY, Keys.MENU_EDITOR_NEW.path()),
                written -> create(player, written),
                () -> open(player));
    }

    private void create(Player player, String written) {
        Optional<MinionTypeId> accepted = asIdentifier(written);
        if (accepted.isEmpty()) {
            messages.send(player, Keys.EDITOR_BAD_ID, Text.placeholder("input", written));
            scheduler.entity(player, () -> open(player));
            return;
        }
        MinionTypeId id = accepted.get();
        scheduler.async(() -> {
            boolean made = writer.create(id);
            if (made) {
                contentChanged.run();
            }
            scheduler.entity(player, () -> {
                messages.send(
                        player, made ? Keys.EDITOR_CREATED : Keys.EDITOR_EXISTS, Text.placeholder("name", id.value()));
                openProperties(player, id);
            });
        });
    }

    private void delete(Player player, MinionTypeId id) {
        scheduler.async(() -> {
            boolean gone = writer.delete(id);
            if (gone) {
                contentChanged.run();
            }
            scheduler.entity(player, () -> {
                messages.send(
                        player, gone ? Keys.EDITOR_DELETED : Keys.UNKNOWN_TYPE, Text.placeholder("name", id.value()));
                open(player);
            });
        });
    }

    private static Optional<MinionTypeId> asIdentifier(String written) {
        try {
            return Optional.of(new MinionTypeId(written.strip().toLowerCase(Locale.ROOT)));
        } catch (IllegalArgumentException refused) {
            return Optional.empty();
        }
    }

    private Optional<MinionType> found(MinionTypeId id) {
        return catalogue.get().byId(id);
    }

    private static MinionTypeId idOf(MenuActionContext context) {
        return row(context.context()).type().id();
    }

    private static Row row(MenuContext context) {
        return context.entry(Row.class);
    }
}
