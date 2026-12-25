package com.uxplima.minions.application.message;

import com.uxplima.uxmlib.text.message.MessageKey;

public enum Keys implements MessageKey {
    USAGE("admin.usage", "<tag:'MINIONS'> <body>Add <value>help<body> after this command to see everything it does."),
    VERSION("admin.version", "<tag:'MINIONS'> <body>uxmMinions <value><version>"),
    DOCTOR_HEADER("admin.doctor.header", "<h:'How this plugin is'>"),
    DOCTOR_OK("admin.doctor.ok", "<good>ok<body>  <value><check><body>: <subtext><said>"),
    DOCTOR_WARN("admin.doctor.warn", "<warn>warn<body>  <value><check><body>: <subtext><said>"),
    DOCTOR_FAIL("admin.doctor.fail", "<bad>fail<body>  <value><check><body>: <subtext><said>"),
    DOCTOR_WELL("admin.doctor.well", "<tag:'MINIONS'> <body>Everything answered."),
    DOCTOR_UNWELL(
            "admin.doctor.unwell",
            "<etag:'ERROR'> <body>Something is wrong above. The console carries the whole of it."),
    DOCTOR_CHECK_STORAGE("admin.doctor.check.storage", "storage"),
    DOCTOR_CHECK_TYPES("admin.doctor.check.types", "minion types"),
    DOCTOR_CHECK_ECONOMY("admin.doctor.check.economy", "economy"),
    DOCTOR_CHECK_CLAIMS("admin.doctor.check.claims", "claims"),
    DOCTOR_CHECK_WINDOWS("admin.doctor.check.windows", "menus"),
    DOCTOR_CHECK_PLACEHOLDERS("admin.doctor.check.placeholders", "placeholders"),
    DOCTOR_STORAGE_ANSWERED("admin.doctor.storage.answered", "the database answered: <where>"),
    DOCTOR_STORAGE_SILENT(
            "admin.doctor.storage.silent", "the storage did not answer, so no minion, stock or bank works"),
    DOCTOR_TYPES_NONE("admin.doctor.types.none", "no minion type was read, so no minion can be placed"),
    DOCTOR_TYPES_READ("admin.doctor.types.read", "<found> read"),
    DOCTOR_TYPES_REFUSED(
            "admin.doctor.types.refused", "<found> read, <problems> files were refused; the console says why"),
    DOCTOR_ECONOMY_PRESENT("admin.doctor.economy.present", "an economy plugin answered"),
    DOCTOR_ECONOMY_ABSENT("admin.doctor.economy.absent", "no economy plugin answered, so a seller minion pays nothing"),
    DOCTOR_CLAIMS_PRESENT("admin.doctor.claims.present", "a claim plugin answered"),
    DOCTOR_CLAIMS_ABSENT("admin.doctor.claims.absent", "no claim plugin is installed, so the land rules do nothing"),
    DOCTOR_WINDOWS_NONE("admin.doctor.windows.none", "no menu file was read, so no menu can open"),
    DOCTOR_WINDOWS_READ("admin.doctor.windows.read", "<count> read"),
    DOCTOR_PLACEHOLDERS_PUBLISHED("admin.doctor.placeholders.published", "published"),
    DOCTOR_PLACEHOLDERS_ABSENT(
            "admin.doctor.placeholders.absent",
            "PlaceholderAPI is not on this server, so our placeholders show nothing; the rest works"),
    RELOADED("admin.reloaded", "<tag:'MINIONS'> <body>The configuration is loaded again, in <value><ms><body> ms."),
    RELOAD_FAILED("admin.reload-failed", "<etag:'ERROR'> <body>The reload failed. The console holds the reason."),
    RELOAD_READ(
            "admin.reload-read",
            "<body>Read again: <value><types><body> types, <value><fuel><body> fuel grades, <value><skins><body>"
                    + " suits, <value><menus><body> windows, the words, the palette and the smelting table."),
    RESTART_NEEDED("admin.restart-needed", "<body>These are read once, and they still need a restart:"),
    RESTART_STORAGE("admin.restart-storage", "<subtext>the storage backend and the table prefix"),
    RESTART_COMMANDS("admin.restart-commands", "<subtext>commands.conf: every name, alias and switch in it"),
    RESTART_TIMERS("admin.restart-timers", "<subtext>every interval: the walk, the sweeps and the claim watch"),
    RESTART_PRICES("admin.restart-prices", "<subtext>prices.sources, and prices.conf behind it"),
    RESTART_CLAIMS("admin.restart-claims", "<subtext>claims.disabled-providers, which is detected once"),
    RESTART_LEDGER("admin.restart-ledger", "<subtext>ledger.enabled"),

    INVALID_NAME(
            "error.invalid-name",
            "<etag:'ERROR'> <body>A name is one character to <value><most><body>. Write a single hyphen to take"
                    + " one off."),

    GRANTED(
            "admin.granted",
            "<tag:'MINIONS'> <body><value><player><body> now has <value><amount><body> extra minion slots."),
    ADMIN_REMOVED("admin.removed", "<tag:'MINIONS'> <body>Minion <value><id><body> is removed."),
    ADMIN_RESTORED(
            "admin.restored", "<tag:'MINIONS'> <body>Minion <value><id><body> is restored to <value><player><body>."),
    ADMIN_FOUND(
            "admin.found",
            "<tag:'MINIONS'> <body>Minion <value><id><body> stands at <value><world> <x> <y> <z><body>."),
    ADMIN_GIVEN(
            "admin.given",
            "<tag:'MINIONS'> <body><value><player><body> was given a level <value><level><body>"
                    + " <value><type><body> minion."),
    ADMIN_MIGRATED(
            "admin.migrated", "<tag:'MINIONS'> <body>Read <value><count><body> minions from <value><source><body>."),
    ADMIN_MIGRATION_LOOKED("admin.migration-looked", "<body>Looked in <value><where><body>."),
    ADMIN_MIGRATION_SKIPPED(
            "admin.migration-skipped",
            "<tag:'MINIONS'> <body><value><count><body> were left where they were. The console says why."),
    ADMIN_MIGRATION_LEFT("admin.migration-left", "<body>Not carried: <subtext><what>"),
    ADMIN_NO_MIGRATION(
            "admin.no-migration", "<etag:'ERROR'> <body>No data of <value><source><body> was found to read."),

    UNKNOWN_MINION("error.unknown-minion", "<etag:'ERROR'> <body>There is no minion with the id <value><id><body>."),
    UNKNOWN_TYPE(
            "error.unknown-type", "<etag:'ERROR'> <body>This server has no minion type called <value><type><body>."),
    UNKNOWN_PLAYER(
            "error.unknown-player",
            "<etag:'ERROR'> <body>This server has never seen a player called <value><player><body>."),
    MENU_MISSING(
            "error.menu-missing",
            "<etag:'ERROR'> <body>The <value><menu><body> window could not be read. The console holds the reason."),

    PLACED("minion.placed", "<tag:'MINIONS'> <body>Your <value><type><body> minion is placed."),
    PLACE_UNRECORDED(
            "minion.place-unrecorded",
            "<etag:'ERROR'> <body>That placement could not be written down, so the minion is back in your"
                    + " inventory."),
    PICKED_UP("minion.picked-up", "<tag:'MINIONS'> <body>The minion is in your inventory. Nothing was lost."),
    UPGRADED("minion.upgraded", "<tag:'MINIONS'> <body>The minion is now level <value><level><body>."),
    AT_TOP("minion.at-top", "<tag:'MINIONS'> <body>This minion is at the top of its curve."),
    NOT_PAID("minion.not-paid", "<etag:'ERROR'> <body>Nothing was taken, because the whole price could not be paid."),
    NOT_YOURS("minion.not-yours", "<etag:'ERROR'> <body>This minion is not yours."),
    OCCUPIED("minion.occupied", "<etag:'ERROR'> <body>A minion already stands on that block."),
    BLOCK_TAKEN(
            "minion.block-taken", "<etag:'ERROR'> <body>Another minion already works that block. Two never work one."),
    NOT_YOUR_LAND("minion.not-your-land", "<etag:'ERROR'> <body>You may not build here."),
    DUPLICATE(
            "minion.duplicate",
            "<etag:'ERROR'> <body>That minion is already placed somewhere. The attempt is written down."),
    OVER_TOTAL(
            "minion.over-total",
            "<etag:'ERROR'> <body>You have <value><placed><body> of <value><limit><body> minions."),
    OVER_TYPE(
            "minion.over-type",
            "<etag:'ERROR'> <body>You have <value><placed><body> of <value><limit><body> <value><type><body> minions."),
    OVER_CHUNK("minion.over-chunk", "<etag:'ERROR'> <body>This chunk already holds <value><limit><body> minions."),
    WORLD_REFUSED("minion.world-refused", "<etag:'ERROR'> <body>Minions are not placed in <value><world><body>."),
    REFUELLED("minion.refuelled", "<tag:'MINIONS'> <body>The minion has <value><actions><body> actions of fuel."),
    NO_FUEL_HELD("minion.no-fuel-held", "<etag:'ERROR'> <body>You are not holding anything this server burns."),
    SKIN_WORN("minion.skin-worn", "<tag:'MINIONS'> <body>The minion is wearing <value><skin><body>."),
    SKIN_LOCKED("minion.skin-locked", "<etag:'ERROR'> <body>That suit is not open to you."),
    TRUSTED("minion.trusted", "<tag:'MINIONS'> <body><value><player><body> may now use this minion."),
    UNTRUSTED("minion.untrusted", "<tag:'MINIONS'> <body><value><player><body> may no longer use this minion."),
    DESTINATION_SET(
            "minion.destination", "<tag:'MINIONS'> <body>Where the output goes now: <value><destination><body>."),
    DESTINATION_REFUSED(
            "minion.destination-refused", "<etag:'ERROR'> <body>That destination is not open on this server."),
    TURNED("minion.turned", "<tag:'MINIONS'> <body>The minion faces <value><facing><body>."),
    NAMED("minion.named", "<tag:'MINIONS'> <body>The minion is called <value><name><body> now."),
    NAME_CLEARED("minion.name-cleared", "<tag:'MINIONS'> <body>The minion reads as its type again."),
    TELEPORTED("minion.teleported", "<tag:'MINIONS'> <body>You are at the minion. It cost <value><amount><body>."),
    TELEPORT_POOR("minion.teleport-poor", "<etag:'ERROR'> <body>You cannot afford the teleport."),
    TELEPORT_OFF("minion.teleport-off", "<etag:'ERROR'> <body>Teleporting to a minion is off on this server."),
    TELEPORT_WAIT(
            "minion.teleport-wait",
            "<etag:'ERROR'> <body>Wait <value><seconds><body> more seconds before you travel again."),
    CONSUME_OFF(
            "minion.consume-off", "<etag:'ERROR'> <body>Consuming a minion to upgrade another is off on this server."),
    CONSUME_WRONG_TYPE(
            "minion.consume-wrong-type", "<etag:'ERROR'> <body>A minion is only consumed into one of its own type."),
    CONSUME_WRONG_LEVEL(
            "minion.consume-wrong-level", "<etag:'ERROR'> <body>A minion is only consumed into one of its own level."),
    CONSUME_SAME("minion.consume-same", "<etag:'ERROR'> <body>A minion is not consumed into itself."),
    CONSUME_NO_CANDIDATE(
            "minion.consume-no-candidate",
            "<etag:'ERROR'> <body>You have no other minion of this type at this level to consume."),
    CONSUMED(
            "minion.consumed",
            "<tag:'MINIONS'> <body>One minion was consumed, and the other is level <value><level><body>."),
    BANK_COLLECTED("minion.bank-collected", "<tag:'MINIONS'> <body>You took <value><amount><body> out of the minion."),
    BANK_EMPTY("minion.bank-empty", "<tag:'MINIONS'> <body>This minion is holding nothing for you yet."),
    BANK_REFUSED(
            "minion.bank-refused",
            "<etag:'ERROR'> <body>The economy refused the payment, so the money is back in the minion."),
    ADMIN_NO_ROOM(
            "minion.admin-no-room",
            "<etag:'ERROR'> <body><value><player><body> has no room for it, so nothing was handed over."),
    TAKEN_OUT("minion.taken-out", "<tag:'MINIONS'> <body>The minion is in your hand again."),
    POCKET_EMPTY(
            "minion.pocket-empty",
            "<etag:'ERROR'> <body>That minion is not put away any more, so there was nothing to take out."),
    NO_ROOM(
            "minion.no-room",
            "<etag:'ERROR'> <body>Your inventory is full, so there is nowhere to put it. Nothing was taken"
                    + " and nothing was paid."),
    INVENTORY_FULL(
            "minion.inventory-full", "<etag:'ERROR'> <body>Your inventory is full, so the rest stayed in the minion."),
    TOOL_OFF("minion.tool-off", "<etag:'ERROR'> <body>A minion does not wear its tool on this server."),
    TOOL_NOT_WORN("minion.tool-not-worn", "<tag:'MINIONS'> <body>This minion holds nothing that wears."),
    TOOL_NOT_HELD(
            "minion.tool-not-held", "<etag:'ERROR'> <body>You are not carrying a <value><tool><body> to give it."),
    TOOL_REPLACED("minion.tool-replaced", "<tag:'MINIONS'> <body>The minion has a fresh <value><tool><body>."),
    REPORT_HEADER("minion.report-header", "<h:'Earnings'> <subtext>What your minions have paid you"),
    REPORT_LINE("minion.report-line", "<icon>•</icon> <value><caps><type></caps> <money><caps><amount></caps>"),
    REPORT_TOTAL("minion.report-total", "<icon>•</icon> <body>Total <money><caps><amount></caps>"),
    REPORT_GONE("minion.report-gone", "minions you no longer have"),
    REPORT_MINION(
            "minion.report-minion", "<tag:'MINIONS'> <body>Minion <value><id><body> has paid <value><amount><body>."),
    REPORT_EMPTY("minion.report-empty", "<tag:'MINIONS'> <body>Your minions have not paid you anything yet."),
    NONE_PLACED("minion.none-placed", "<tag:'MINIONS'> <body>You have not placed a minion yet."),
    CLAIM_LOST(
            "minion.claim-lost",
            "<tag:'MINIONS'> <body>The land under one of your minions is gone. It was returned to you."),
    CLAIM_REMOVED(
            "minion.claim-removed",
            "<tag:'MINIONS'> <body>The land under one of your minions is gone, and the minion with it."),

    LANGUAGE_CURRENT("language.current", "<tag:'MINIONS'> <body>You read this in <value><language><body>."),
    LANGUAGE_CHOICES("language.choices", "<tag:'MINIONS'> <body>You may read it in <value><languages><body>."),
    LANGUAGE_CHANGED("language.changed", "<tag:'MINIONS'> <body>You now read this in <value><language><body>."),
    LANGUAGE_ALREADY("language.already", "<tag:'MINIONS'> <body>You already read this in <value><language><body>."),
    LANGUAGE_RESET("language.reset", "<tag:'MINIONS'> <body>You no longer have a language of your own."),
    LANGUAGE_SEPARATOR("language.separator", "<dim>, "),
    LANGUAGE_UNKNOWN(
            "language.unknown",
            "<etag:'ERROR'> <body>This server has no <value><input><body>. It has <value><languages><body>."),
    LANGUAGE_FORCED(
            "language.forced",
            "<etag:'ERROR'> <body>This server reads one language, and it is <value><language><body>."),
    LANGUAGE_SET_PLAYER(
            "language.set-player", "<tag:'MINIONS'> <value><player><body> now reads <value><language><body>."),
    LANGUAGE_SET_PLAYER_AWAY(
            "language.set-player-away",
            "<tag:'MINIONS'> <value><player><body> is away and reads <value><language><body> from their next join."),
    LANGUAGE_RESET_PLAYER(
            "language.reset-player", "<tag:'MINIONS'> <value><player><body> no longer has a language of their own."),
    LANGUAGE_RESET_PLAYER_AWAY(
            "language.reset-player-away",
            "<tag:'MINIONS'> <value><player><body> is away, and their language is cleared at their next join."),
    LANGUAGE_FORCED_ANYWAY(
            "language.forced-anyway",
            "<tag:'MINIONS'> <body>It is kept, and everyone reads <value><language><body> while that is forced."),
    LANGUAGE_UNKNOWN_PLAYER(
            "language.unknown-player", "<etag:'ERROR'> <body>Nobody called <value><input><body> has played here."),

    COMMAND_NO_PERMISSION("command.no-permission", "<etag:'ERROR'> <body>You do not have permission to do that."),

    COMMAND_PLAYER_ONLY("command.player-only", "<etag:'ERROR'> <body>Only a player can run this command."),
    COMMAND_INVALID_VALUE(
            "command.invalid-value",
            "<etag:'ERROR'> <body><value><input><body> is not a valid <value><argument><body>."),
    COMMAND_INVALID_VALUE_WHY(
            "command.invalid-value-why",
            "<etag:'ERROR'> <body><value><input><body> is not a valid <value><argument><body>: <subtext><reason>"),
    COMMAND_NOT_ONE_OF(
            "command.not-one-of",
            "<etag:'ERROR'> <body><value><input><body> is not a valid <value><argument><body>. Try one of <value><allowed><body>."),
    COMMAND_INVALID_ARGUMENT("command.invalid-argument", "<etag:'ERROR'> <body><detail>"),
    COMMAND_BAD_ARGUMENT("command.bad-argument", "<etag:'ERROR'> <body>That argument is not valid."),
    COMMAND_INTERNAL_ERROR(
            "command.internal-error",
            "<etag:'ERROR'> <body>Something went wrong while running this command. The console holds the reason."),
    COMMAND_ON_COOLDOWN(
            "command.on-cooldown", "<etag:'ERROR'> <body>Wait <value><time><body> before you use this again."),
    COMMAND_USAGE_HEADER("command.usage-header", "<h:'Usage'>"),
    COMMAND_HELP_HEADER(
            "command.help-header", "<h:'Help'> <dim>/<value><command> <dim>(<value><page><dim>/<value><pages><dim>)"),
    COMMAND_HELP_ENTRY("command.help-entry", "<value>/<command><dim><arguments> • <subtext><description>"),
    COMMAND_HELP_ENTRY_BARE("command.help-entry-bare", "<value>/<command><dim><arguments>"),
    COMMAND_HELP_FILL_HINT("command.help-fill-hint", "<subtext>Click to write this command."),
    COMMAND_HELP_PAGE_HINT("command.help-page-hint", "<subtext>Page <value><page>"),
    COMMAND_HELP_PREVIOUS("command.help-previous", "<value>« previous"),
    COMMAND_HELP_NEXT("command.help-next", "<value>next »"),

    EDITOR_BAD_ID(
            "editor.bad-id",
            "<etag:'ERROR'> <body><value><input><body> will not do as an id."
                    + " Use lower case letters, digits, a dash or an underscore."),
    EDITOR_CREATED("editor.created", "<tag:'MINIONS'> <body><value><name><body> is written. Open it and fill it in."),
    EDITOR_EXISTS("editor.exists", "<etag:'ERROR'> <body>A file already carries the id <value><name><body>."),
    EDITOR_DELETED("editor.deleted", "<tag:'MINIONS'> <body><value><name><body> is gone."),
    EDITOR_OFF(
            "editor.off",
            "<etag:'ERROR'> <body>The in-game editor is off on this server."
                    + " Turn it on with <value>editor.enabled<body> in config.conf."),
    MENU_LORE_DESCRIPTION("menu.lore.description", "Description"),
    MENU_LORE_DETAILS("menu.lore.details", "Details"),
    MENU_BUTTON_BACK("menu.button.back", "<accent>« Back"),
    MENU_EDITOR_CRUMB("menu.editor.crumb", "Type"),
    MENU_EDITOR_TYPE_CRUMB("menu.editor.type-crumb", "Editing"),
    MENU_EDITOR_DESCRIPTION("menu.editor.description", "Every line of the file, on a button."),
    MENU_EDITOR_VALUE("menu.editor.value", "<value>"),
    MENU_EDITOR_ACTION("menu.editor.action", "Click to change"),
    MENU_EDITOR_ACTION_EDIT("menu.editor.action-edit", "Click to edit"),
    MENU_EDITOR_ACTION_LIST("menu.editor.action-list", "Click to open the list"),
    MENU_EDITOR_PICK("menu.editor.pick", "Click to pick the next one"),
    MENU_EDITOR_NEW("menu.editor.new", "Type the id of the new minion type"),
    MENU_EDITOR_DELETE("menu.editor.delete", "Delete this type"),
    MENU_EDITOR_DELETE_CONFIRM("menu.editor.delete-confirm", "Click again to delete it"),
    MENU_EDITOR_ID_LABEL("menu.editor.id-label", "Id"),
    MENU_EDITOR_LEVELS_LABEL("menu.editor.levels-label", "Levels"),
    MENU_EDITOR_JOB_LABEL("menu.editor.job-label", "Job"),
    MENU_EDITOR_NAME("menu.editor.name", "The name a player reads"),
    MENU_EDITOR_JOB("menu.editor.job", "What this type does"),
    MENU_EDITOR_ICON("menu.editor.icon", "The material the menus draw it with"),
    MENU_EDITOR_INTERVAL("menu.editor.interval", "Ticks between two actions, before fuel takes its share"),
    MENU_EDITOR_TARGETS("menu.editor.targets", "What it acts on, empty for everything not refused"),
    MENU_EDITOR_BLACKLIST("menu.editor.blacklist", "What it never acts on, whatever the targets say"),
    MENU_EDITOR_EFFECTS("menu.editor.effects", "What a healer runs on everybody it reaches"),
    MENU_EDITOR_LIST_TITLE("menu.editor.list.title", "Lines"),
    MENU_EDITOR_LIST_ENTRY("menu.editor.list.entry", "<value><line>"),
    MENU_EDITOR_LIST_HINTS("menu.editor.list.hints", "<subtext>Left click to change it, right click to remove it."),
    MENU_EDITOR_LIST_ADD("menu.editor.list.add", "<accent>Add a line"),
    MENU_EDITOR_LIST_ADD_PROMPT("menu.editor.list.add-prompt", "Type the line to add"),
    MENU_EDITOR_LIST_EDIT_PROMPT("menu.editor.list.edit-prompt", "Type the line again"),
    MENU_EDITOR_LIST_REMOVE_CONFIRM("menu.editor.list.remove-confirm", "Right click again to remove it"),
    MENU_EDITOR_LIST_EMPTY("menu.editor.list.empty", "nothing yet");

    private static final String ERROR_TAG = "<etag:";

    public static final String DOCTOR_CHECKS = "admin.doctor.check";

    private final String path;
    private final String defaultTemplate;

    Keys(String path, String defaultTemplate) {
        this.path = path;
        this.defaultTemplate = defaultTemplate;
    }

    @Override
    public String path() {
        return path;
    }

    @Override
    public String defaultTemplate() {
        return defaultTemplate;
    }

    public boolean isRefusal() {
        return defaultTemplate.startsWith(ERROR_TAG);
    }
}
