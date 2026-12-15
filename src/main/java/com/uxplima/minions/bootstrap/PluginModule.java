package com.uxplima.minions.bootstrap;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import com.uxplima.minions.adapter.inbound.command.AdminCommand;
import com.uxplima.minions.adapter.inbound.command.CommandLane;
import com.uxplima.minions.adapter.inbound.command.EarningsReport;
import com.uxplima.minions.adapter.inbound.command.LanguageSuggestions;
import com.uxplima.minions.adapter.inbound.command.MinionsCommand;
import com.uxplima.minions.adapter.inbound.gui.ClickLane;
import com.uxplima.minions.adapter.inbound.gui.EditorLayouts;
import com.uxplima.minions.adapter.inbound.gui.MenuPurse;
import com.uxplima.minions.adapter.inbound.gui.MenuRows;
import com.uxplima.minions.adapter.inbound.gui.MenuSweep;
import com.uxplima.minions.adapter.inbound.gui.MinionClicks;
import com.uxplima.minions.adapter.inbound.gui.MinionConsume;
import com.uxplima.minions.adapter.inbound.gui.MinionMenu;
import com.uxplima.minions.adapter.inbound.gui.OutcomeMoments;
import com.uxplima.minions.adapter.inbound.gui.TypeEditor;
import com.uxplima.minions.adapter.inbound.gui.view.EditorTiles;
import com.uxplima.minions.adapter.inbound.gui.view.MenuSnapshots;
import com.uxplima.minions.adapter.inbound.gui.view.MenuValues;
import com.uxplima.minions.adapter.inbound.gui.view.StorageModes;
import com.uxplima.minions.adapter.inbound.listener.ClaimWatch;
import com.uxplima.minions.adapter.inbound.listener.LanguageListener;
import com.uxplima.minions.adapter.inbound.listener.MinionClickListener;
import com.uxplima.minions.adapter.inbound.listener.MinionViewListener;
import com.uxplima.minions.adapter.inbound.listener.MinionWorldListener;
import com.uxplima.minions.adapter.inbound.listener.PlayerPositions;
import com.uxplima.minions.adapter.inbound.listener.StandingBlocks;
import com.uxplima.minions.adapter.outbound.MinionItems;
import com.uxplima.minions.adapter.outbound.MinionPlaceholders;
import com.uxplima.minions.adapter.outbound.OwnerFacts;
import com.uxplima.minions.adapter.outbound.OwnerSweep;
import com.uxplima.minions.adapter.outbound.PluginHealth;
import com.uxplima.minions.adapter.outbound.PluginSettings;
import com.uxplima.minions.adapter.outbound.Words;
import com.uxplima.minions.adapter.outbound.claim.ClaimFence;
import com.uxplima.minions.adapter.outbound.claim.SeamClaims;
import com.uxplima.minions.adapter.outbound.config.ContentLines;
import com.uxplima.minions.adapter.outbound.config.FuelFiles;
import com.uxplima.minions.adapter.outbound.config.SkinFiles;
import com.uxplima.minions.adapter.outbound.config.TypeFiles;
import com.uxplima.minions.adapter.outbound.config.TypeWriter;
import com.uxplima.minions.adapter.outbound.economy.MinionsWallet;
import com.uxplima.minions.adapter.outbound.economy.ServerCurrencies;
import com.uxplima.minions.adapter.outbound.job.BukkitJobRunner;
import com.uxplima.minions.adapter.outbound.job.CustomJobs;
import com.uxplima.minions.adapter.outbound.job.FurnaceSmelting;
import com.uxplima.minions.adapter.outbound.job.HealJob;
import com.uxplima.minions.adapter.outbound.job.MinionKills;
import com.uxplima.minions.adapter.outbound.job.MobJob;
import com.uxplima.minions.adapter.outbound.job.SpawnerJob;
import com.uxplima.minions.adapter.outbound.job.SpawnerOrigins;
import com.uxplima.minions.adapter.outbound.job.SupportJob;
import com.uxplima.minions.adapter.outbound.migrate.JetsMinionsData;
import com.uxplima.minions.adapter.outbound.migrate.LitMinionsData;
import com.uxplima.minions.adapter.outbound.migrate.Migrations;
import com.uxplima.minions.adapter.outbound.price.FilePrices;
import com.uxplima.minions.adapter.outbound.price.ShopPrices;
import com.uxplima.minions.adapter.outbound.render.MinionHolograms;
import com.uxplima.minions.adapter.outbound.render.NpcPacketFactory;
import com.uxplima.minions.adapter.outbound.render.PacketMinionView;
import com.uxplima.minions.adapter.outbound.store.MinionsDatabase;
import com.uxplima.minions.adapter.outbound.store.SqlAuditTrail;
import com.uxplima.minions.adapter.outbound.store.SqlBank;
import com.uxplima.minions.adapter.outbound.store.SqlGivenTools;
import com.uxplima.minions.adapter.outbound.store.SqlLedger;
import com.uxplima.minions.adapter.outbound.store.SqlMinionRepository;
import com.uxplima.minions.adapter.outbound.store.SqlSlotGrants;
import com.uxplima.minions.adapter.outbound.store.SqlStockRepository;
import com.uxplima.minions.adapter.outbound.store.SqlToolWear;
import com.uxplima.minions.adapter.outbound.store.SqlTransactions;
import com.uxplima.minions.adapter.outbound.store.SqlTrustList;
import com.uxplima.minions.adapter.outbound.tool.ToolItems;
import com.uxplima.minions.adapter.outbound.upgrade.ConditionLevelPayment;
import com.uxplima.minions.adapter.outbound.world.BukkitChunkGate;
import com.uxplima.minions.adapter.outbound.world.BukkitContainers;
import com.uxplima.minions.adapter.outbound.world.BukkitDurability;
import com.uxplima.minions.adapter.outbound.world.BukkitExperience;
import com.uxplima.minions.adapter.outbound.world.BukkitOwnerPresence;
import com.uxplima.minions.adapter.outbound.world.BukkitPermissions;
import com.uxplima.minions.adapter.outbound.world.SchedulerWorkQueue;
import com.uxplima.minions.adapter.outbound.world.WalletPayouts;
import com.uxplima.minions.api.MinionJobs;
import com.uxplima.minions.application.catalogue.MinionTypes;
import com.uxplima.minions.application.catalogue.UpgradeBlocks;
import com.uxplima.minions.application.message.Keys;
import com.uxplima.minions.application.output.Destinations;
import com.uxplima.minions.application.output.Proceeds;
import com.uxplima.minions.application.place.PlaceMinion;
import com.uxplima.minions.application.port.Claims;
import com.uxplima.minions.application.port.Prices;
import com.uxplima.minions.application.port.Smelting;
import com.uxplima.minions.application.sell.PriceChain;
import com.uxplima.minions.application.sell.SellStock;
import com.uxplima.minions.application.upgrade.ConsumeMinion;
import com.uxplima.minions.application.upgrade.UpgradeMinion;
import com.uxplima.minions.application.work.ActionClock;
import com.uxplima.minions.application.work.FuelPolicy;
import com.uxplima.minions.application.work.MinionStatus;
import com.uxplima.minions.application.work.MinionTick;
import com.uxplima.minions.application.work.ToolPolicy;
import com.uxplima.minions.application.work.WalkClock;
import com.uxplima.minions.domain.Destination;
import com.uxplima.minions.domain.skin.Skins;
import com.uxplima.uxmlib.bedrock.BedrockDetector;
import com.uxplima.uxmlib.bedrock.BedrockScreen;
import com.uxplima.uxmlib.claim.ClaimProvider;
import com.uxplima.uxmlib.claim.ClaimProviders;
import com.uxplima.uxmlib.claim.ClaimProvidersConfig;
import com.uxplima.uxmlib.command.annotation.AnnotatedCommands;
import com.uxplima.uxmlib.command.annotation.CommandMessages;
import com.uxplima.uxmlib.command.annotation.ConfiguredCommands;
import com.uxplima.uxmlib.command.annotation.ParamResolvers;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.common.Log;
import com.uxplima.uxmlib.condition.ItemStore;
import com.uxplima.uxmlib.condition.Wallet;
import com.uxplima.uxmlib.config.FeatureFiles;
import com.uxplima.uxmlib.content.ContentHooks;
import com.uxplima.uxmlib.content.ContentNames;
import com.uxplima.uxmlib.content.Operands;
import com.uxplima.uxmlib.gui.CatalogueWords;
import com.uxplima.uxmlib.gui.anvil.AnvilInput;
import com.uxplima.uxmlib.gui.input.TextInputInstaller;
import com.uxplima.uxmlib.gui.style.MenuSoundsFile;
import com.uxplima.uxmlib.hook.placeholder.PlaceholderExpansions;
import com.uxplima.uxmlib.hook.placeholder.PlaceholderRegistry;
import com.uxplima.uxmlib.item.ItemConfig;
import com.uxplima.uxmlib.menu.MenuBasics;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.render.EditorRenderer;
import com.uxplima.uxmlib.menu.render.ItemRenderer;
import com.uxplima.uxmlib.menu.render.MenuRenderer;
import com.uxplima.uxmlib.menu.runtime.MenuListener;
import com.uxplima.uxmlib.packet.npc.NpcPackets;
import com.uxplima.uxmlib.scheduler.PaperScheduler;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.scheduler.TaskHandle;
import com.uxplima.uxmlib.text.language.FilePlayerLanguages;
import com.uxplima.uxmlib.text.language.LanguageChoices;
import com.uxplima.uxmlib.text.language.LanguageFileUpdates;
import com.uxplima.uxmlib.text.language.LanguageResolver;
import com.uxplima.uxmlib.text.language.LanguageServices;
import com.uxplima.uxmlib.text.language.Languages;
import com.uxplima.uxmlib.text.message.MessageCatalog;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;
import com.uxplima.uxmlib.text.style.Theme;
import com.uxplima.uxmlib.text.style.ThemeFiles;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.ConfigurateException;

final class PluginModule {

    private @Nullable MinionsWallet wallet;
    private @Nullable PriceChain prices;
    private static final String MESSAGES = "messages";

    private static final String TYPES = "types";

    private static final String THEME_FOLDER = "uxmTheme";

    private static final Duration SAVE_PERIOD = Duration.ofMinutes(5);

    private static final Duration ONE_TICK = Duration.ofMillis(50);

    private static final Duration PRUNE_PERIOD = Duration.ofHours(6);

    private final JavaPlugin plugin;

    private final PluginSettings settings;

    private final MinionJobs customJobs = new MinionJobs();

    private @Nullable PlayerPositions positions;

    private @Nullable Runnable unpublish;

    private @Nullable TypeEditor editor;

    private @Nullable AnvilInput anvil;

    private @Nullable Runnable uninstallTextInput;

    private @Nullable StorageModes storageModes;

    private @Nullable Styler styler;

    private @Nullable Messages messages;

    private volatile Languages languages;

    private volatile MinionTypes types = MinionTypes.empty();

    private volatile UpgradeBlocks blocks = UpgradeBlocks.empty();

    private volatile Skins skins = Skins.none();

    private volatile FuelPolicy fuel = FuelPolicy.off();

    private @Nullable FilePlayerLanguages store;

    private @Nullable MinionsDatabase database;

    private int contentRefusals;

    private @Nullable WalletPayouts payouts;

    private @Nullable Claims claimSeam;

    private @Nullable MinionMenu menu;

    private @Nullable MenuListener menuClicks;

    private @Nullable MinionHolograms holograms;

    private @Nullable MenuSnapshots snapshots;

    private @Nullable OwnerFacts owners;

    private @Nullable StandingBlocks standing;

    private @Nullable MinionConsume consuming;

    private @Nullable Smelting smelting;

    private final List<TaskHandle> tasks = new ArrayList<>();

    PluginModule(JavaPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        Path dataFolder = plugin.getDataFolder().toPath();
        extractDefaults(dataFolder);
        this.settings = new PluginSettings(dataFolder.resolve("config.conf"));
        this.languages = readLanguages();
        ContentLines.use(languages.entries(), settings.current().defaultLocale());
        readContent();
    }

    void wire() {
        ContentHooks.nameItemsInFiles(ContentHooks.customItems(plugin.getServer()));
        ContentNames.namedBy(
                ContentHooks.customItems(plugin.getServer()),
                ContentHooks.customMobs(plugin.getServer()),
                ContentHooks.customHarvests(plugin.getServer()));
        if (ContentNames.active()) {
            plugin.getSLF4JLogger().info("Custom content is named by its own id: another plugin answered.");
        }
        Operands.readingSkills(ContentHooks.skillLevels(plugin.getServer()));
        Scheduler scheduler = new PaperScheduler(plugin);
        plugin.getServer().getServicesManager().register(MinionJobs.class, customJobs, plugin, ServicePriority.Normal);
        Path dataFolder = plugin.getDataFolder().toPath();
        reportLanguageProblems();

        FilePlayerLanguages chosen = FilePlayerLanguages.loadedFrom(dataFolder.resolve("languages.conf"));
        this.store = chosen;

        LanguageResolver resolver =
                new LanguageResolver(() -> settings.current().language(), chosen, LanguageServices::registered);

        Messages built = new Messages(styledCatalog(), resolver);
        this.messages = built;
        settings.afterReload(this::reload);

        LanguageChoices choices = new LanguageChoices(
                this::foundLocales, resolver, settings.current().language());

        plugin.getServer().getPluginManager().registerEvents(new LanguageListener(resolver), plugin);
        tasks.add(scheduler.asyncTimer(SAVE_PERIOD, SAVE_PERIOD, handle -> saveChoices()));

        Words words = new Words(built);
        wireMinions(scheduler, built, words, choices, dataFolder);
    }

    private void wireMinions(
            Scheduler scheduler, Messages built, Words words, LanguageChoices choices, Path dataFolder) {
        MinionsDatabase opened = MinionsDatabase.open(
                settings.current().storage(),
                dataFolder,
                SchemaMigrations.load(getClass().getClassLoader()));
        this.database = opened;

        SqlMinionRepository minions = new SqlMinionRepository(opened.database(), opened.tables());
        SqlStockRepository stocks = new SqlStockRepository(opened.database(), opened.tables());
        SqlTrustList trust = new SqlTrustList(opened.database(), opened.tables());
        SqlSlotGrants grants = new SqlSlotGrants(opened.database(), opened.tables());
        SqlAuditTrail audit = new SqlAuditTrail(opened.database(), opened.tables());
        SqlLedger ledger = new SqlLedger(
                opened.database(), opened.tables(), settings.current().ledger().enabled());
        SqlTransactions transactions = new SqlTransactions(opened.database());

        BukkitChunkGate chunks = new BukkitChunkGate(plugin.getServer());
        BukkitOwnerPresence presence = new BukkitOwnerPresence(plugin.getServer());
        BukkitPermissions permissions = new BukkitPermissions(plugin.getServer());
        SchedulerWorkQueue queue = new SchedulerWorkQueue(plugin.getServer(), scheduler);
        BukkitContainers containers = new BukkitContainers(plugin.getServer());
        MinionsWallet wallet = new MinionsWallet(ServerCurrencies.of(
                plugin.getName(), settings.current().economy().treasuryWait(), System.getLogger(plugin.getName())));
        this.wallet = wallet;
        WalletPayouts payouts = new WalletPayouts(
                plugin.getServer(),
                scheduler,
                wallet,
                () -> settings.current().economy().currency(),
                plugin.getSLF4JLogger());
        this.payouts = payouts;
        Claims claims = detectClaims();
        this.claimSeam = claims;

        PriceChain prices = priceChain(dataFolder);
        this.prices = prices;
        reportEconomy();
        MinionStatus status = new MinionStatus();
        ActionClock clock = new ActionClock();

        NpcPackets packets = NpcPacketFactory.create();
        MinionHolograms holograms = new MinionHolograms(
                plugin.getServer(),
                scheduler,
                NpcPacketFactory.holograms(),
                built,
                status,
                settings::current,
                () -> types);
        this.holograms = holograms;
        PacketMinionView view = new PacketMinionView(
                plugin.getServer(),
                scheduler,
                packets,
                () -> types,
                () -> skins,
                () -> settings.current().render().animation());

        SqlBank bank = new SqlBank(opened.database(), opened.tables());
        SqlToolWear toolWear = new SqlToolWear(opened.database(), opened.tables());
        SqlGivenTools givenTools = new SqlGivenTools(opened.database(), opened.tables());
        Proceeds proceeds = new Proceeds(payouts, bank, () -> settings.current().bankingEnabled());
        ToolPolicy tools = new ToolPolicy(
                toolWear,
                givenTools,
                new BukkitDurability(),
                () -> new ToolPolicy.Rules(
                        settings.current().tool().durability(),
                        settings.current().tool().breaksWhenWornOut()),
                () -> settings.current().tool().enchantments(),
                () -> ThreadLocalRandom.current().nextDouble());

        PlayerPositions positions = new PlayerPositions();
        this.positions = positions;

        Destinations output = new Destinations(
                stocks,
                containers,
                permissions,
                prices,
                proceeds,
                ledger,
                destination -> ruleOf(destination),
                () -> settings.current().chestMaxDistance());

        SellStock seller = new SellStock(minions, () -> types, stocks, prices, proceeds, ledger, transactions);
        SpawnerJob spawners = new SpawnerJob();
        SpawnerOrigins origins = new SpawnerOrigins();
        MinionKills kills = new MinionKills();
        MobJob mobs =
                new MobJob(scheduler, origins, kills, () -> settings.current().loops(), MobJob.Targets::hostileOnly);
        SupportJob support = new SupportJob(
                minions,
                () -> types,
                stocks,
                seller,
                () -> fuel,
                () -> settings.current().loops());
        this.smelting =
                FurnaceSmelting.of(plugin.getServer(), settings.current().smeltingOverrides());
        settings.afterReload(() -> this.smelting =
                FurnaceSmelting.of(plugin.getServer(), settings.current().smeltingOverrides()));
        ClaimFence fence =
                new ClaimFence(claims, () -> settings.current().claims().workInsideClaimOnly());
        BukkitJobRunner jobs = new BukkitJobRunner(
                plugin.getServer(),
                view,
                spawners,
                mobs,
                support,
                holograms,
                () -> Objects.requireNonNull(this.smelting, "the smelting table is built before the jobs are"),
                fence,
                (minion, level) ->
                        ToolItems.item(tools.givenTo(minion).written()).orElseGet(() -> materialTool(level.heldItem())),
                (minion, type, level) -> CustomJobs.perform(customJobs, minion, type, level),
                new HealJob(scheduler, trust, wallet, ItemStore.inventory(), positions, words, styler()));

        MinionTick tick = new MinionTick(
                minions,
                () -> types,
                presence,
                chunks,
                clock,
                status,
                () -> fuel,
                queue,
                jobs,
                output,
                tools,
                ledger,
                () -> ThreadLocalRandom.current().nextDouble(),
                new BukkitExperience(plugin.getServer(), scheduler),
                () -> settings.current().experience(),
                () -> settings.current().actionsPerPass());

        PlaceMinion placer = new PlaceMinion(
                minions,
                () -> types,
                claims,
                grants,
                audit,
                () -> settings.current().limits(),
                () -> settings.current().claims().respectBuildPermission());
        ConditionLevelPayment payment = new ConditionLevelPayment(
                plugin.getServer(), scheduler, wallet, ItemStore.inventory(), words, styler());
        UpgradeMinion upgrades = new UpgradeMinion(minions, () -> types, () -> blocks, payment, audit, queue);
        ConsumeMinion consume = new ConsumeMinion(
                minions,
                () -> types,
                transactions,
                audit,
                () -> settings.current().consumeMinion());

        MinionItems items = new MinionItems(
                new NamespacedKey(plugin, MinionItems.ID_KEY), new NamespacedKey(plugin, MinionItems.TYPE_KEY), words);

        MenuSnapshots snapshots = new MenuSnapshots();
        this.snapshots = snapshots;
        MenuSweep menuSweep = new MenuSweep(queue, snapshots, minions, stocks, bank, ledger, tools, () -> types);
        ClickLane lane = new ClickLane(queue, scheduler);
        MenuPurse purse = new MenuPurse(scheduler, wallet, Log.of(plugin.getLogger()), words, styler());

        MinionMenu window = buildMenus(
                built,
                words,
                minions,
                stocks,
                trust,
                status,
                view,
                upgrades,
                payment,
                permissions,
                dataFolder,
                items,
                payouts,
                audit,
                consume,
                bank,
                tools,
                snapshots,
                menuSweep,
                lane,
                purse,
                wallet);
        this.menu = window;
        MinionConsume consuming = Objects.requireNonNull(this.consuming, "the menus build the consume entry");

        registerListeners(
                holograms,
                stocks,
                placer,
                minions,
                items,
                view,
                built,
                permissions,
                spawners,
                origins,
                kills,
                output,
                queue,
                trust,
                window,
                chunks,
                scheduler,
                claims,
                audit,
                lane);
        registerPlaceholders(scheduler, snapshots, minions, ledger, grants, status, built);
        Migrations migrations = new Migrations(
                minions,
                () -> types,
                audit,
                new JetsMinionsData(Log.of(plugin.getLogger())),
                new LitMinionsData(Log.of(plugin.getLogger())));
        registerCommands(
                scheduler,
                new CommandLane(queue, scheduler, built),
                built,
                choices,
                window,
                minions,
                items,
                view,
                ledger,
                grants,
                audit,
                trust,
                consuming,
                migrations,
                dataFolder);

        WalkClock walkClock = new WalkClock();
        Duration period = ONE_TICK.multipliedBy(settings.current().tickIntervalTicks());
        tasks.add(scheduler.asyncTimer(period, period, handle -> tick.walk(walkClock.ticks())));
        tasks.add(scheduler.asyncTimer(PRUNE_PERIOD, PRUNE_PERIOD, handle -> pruneOldRows(ledger, audit)));
        Duration windows = ONE_TICK.multipliedBy(settings.current().render().menuRefreshTicks());
        tasks.add(scheduler.asyncTimer(windows, windows, handle -> menuSweep.sweep()));
    }

    private TypeEditor buildEditor(Path dataFolder, MenuBindings bindings, Menus engine, Messages built) {
        AnvilInput anvilInput = new AnvilInput(plugin);
        anvilInput.install();
        this.anvil = anvilInput;
        CatalogueWords catalogueWords =
                new CatalogueWords(built, styler(), CatalogueWords.Window.none(), MenuValues.WRITTEN_VALUES);
        TextInputInstaller.Installed input = TextInputInstaller.install(
                plugin,
                dataFolder,
                anvilInput,
                catalogueWords,
                new PaperScheduler(plugin),
                Log.of(plugin.getLogger()),
                BedrockDetector.forServer(plugin.getServer()),
                BedrockScreen.forServer(plugin.getServer()));
        this.uninstallTextInput = input.uninstall();
        TypeWriter writer = new TypeWriter(
                dataFolder.resolve(TYPES),
                getClass().getClassLoader(),
                problem -> plugin.getSLF4JLogger().warn("{}", problem));
        return new TypeEditor(
                bindings,
                engine,
                built,
                styler(),
                () -> types,
                writer,
                input.textInput()::prompt,
                catalogueWords,
                dataFolder,
                this::readContent,
                new PaperScheduler(plugin));
    }

    private MinionMenu buildMenus(
            Messages built,
            Words words,
            SqlMinionRepository minions,
            SqlStockRepository stocks,
            SqlTrustList trust,
            MinionStatus status,
            PacketMinionView view,
            UpgradeMinion upgrades,
            ConditionLevelPayment payment,
            BukkitPermissions permissions,
            Path dataFolder,
            MinionItems items,
            WalletPayouts payouts,
            SqlAuditTrail audit,
            ConsumeMinion consume,
            SqlBank bank,
            ToolPolicy tools,
            MenuSnapshots snapshots,
            MenuSweep sweep,
            ClickLane lane,
            MenuPurse purse,
            Wallet wallet) {
        MenuBindings bindings = new MenuBindings();
        MenuRenderer renderer = new MenuRenderer(
                new ItemRenderer(
                        new CatalogueWords(built, styler(), CatalogueWords.Window.none(), MenuValues.WRITTEN_VALUES),
                        () -> styler().theme(),
                        bindings.placeholders()),
                bindings.conditions());
        EditorRenderer editorRenderer = new EditorRenderer(new CatalogueWords(built, styler()), () -> styler().theme());
        Menus engine = Menus.builder(renderer, new PaperScheduler(plugin), bindings.lists())
                .editorRenderer(editorRenderer)
                .openRegistries(bindings.actions(), bindings.conditions())
                .bedrock(BedrockDetector.forServer(plugin.getServer()), BedrockScreen.forServer(plugin.getServer()))
                .build();
        MenuBasics.register(bindings, engine);
        MenuSoundsFile menuSounds =
                MenuSoundsFile.read(plugin.getDataFolder().toPath().resolve("config.conf"), "menu.sounds");
        settings.afterReload(menuSounds::reload);
        MenuListener clicks = MenuListener.builder(
                        renderer, bindings.actions(), bindings.conditions(), new PaperScheduler(plugin), plugin)
                .feedback(menuSounds)
                .build();
        clicks.install();
        this.menuClicks = clicks;

        OutcomeMoments outcomes = new OutcomeMoments(
                plugin.getServer(), new PaperScheduler(plugin), settings::current, wallet, words, styler());

        MinionMenu window = new MinionMenu(
                bindings,
                engine,
                dataFolder,
                Log.of(plugin.getLogger()),
                built,
                words,
                minions,
                view,
                upgrades,
                permissions,
                settings,
                outcomes,
                () -> fuel,
                () -> skins,
                sweep,
                lane);
        StorageModes modes = new StorageModes();
        this.storageModes = modes;
        new MenuRows(
                bindings,
                minions,
                stocks,
                trust,
                () -> types,
                () -> blocks,
                () -> fuel,
                () -> skins,
                payment,
                sweep,
                modes);
        this.consuming = new MinionConsume(bindings, consume, minions, view, built, lane, outcomes);

        this.editor = settings.current().editorEnabled() ? buildEditor(dataFolder, bindings, engine, built) : null;
        new EditorTiles(bindings, built, styler());

        new MinionClicks(
                bindings,
                engine,
                plugin.getServer(),
                built,
                minions,
                () -> types,
                stocks,
                trust,
                items,
                view,
                payouts,
                audit,
                settings,
                outcomes,
                () -> fuel,
                bank,
                tools,
                modes,
                sweep,
                lane,
                purse,
                window::subjectOf);

        new MenuValues(
                bindings,
                snapshots,
                words,
                () -> types,
                status,
                permissions,
                modes,
                plugin.getServer(),
                () -> skins,
                purse);

        for (String unanswered : window.problems(bindings)) {
            plugin.getSLF4JLogger().warn("A minion window names '{}', and nothing answers it.", unanswered);
        }
        return window;
    }

    private void registerListeners(
            MinionHolograms holograms,
            SqlStockRepository stocks,
            PlaceMinion placer,
            SqlMinionRepository minions,
            MinionItems items,
            PacketMinionView view,
            Messages built,
            BukkitPermissions permissions,
            SpawnerJob spawners,
            SpawnerOrigins origins,
            MinionKills kills,
            Destinations output,
            SchedulerWorkQueue queue,
            SqlTrustList trust,
            MinionMenu window,
            BukkitChunkGate chunks,
            Scheduler scheduler,
            Claims claims,
            SqlAuditTrail audit,
            ClickLane lane) {
        StandingBlocks standing = new StandingBlocks();
        this.standing = standing;
        MinionWorldListener world = new MinionWorldListener(
                placer,
                minions,
                () -> types,
                items,
                view,
                built,
                permissions,
                spawners,
                origins,
                kills,
                output,
                queue,
                lane,
                standing,
                Log.of(plugin.getLogger()),
                () -> settings.current().bypassPermission());
        MinionClickListener clicks = new MinionClickListener(
                view,
                minions,
                trust,
                window,
                built,
                claims,
                lane,
                () -> settings.current().claims().leaderBypass());
        MinionViewListener viewers = new MinionViewListener(
                minions,
                chunks,
                view,
                plugin.getServer(),
                () -> settings.current().render().viewDistance(),
                holograms,
                stocks,
                () -> types,
                standing,
                Objects.requireNonNull(storageModes, "the windows are built before the listeners are"),
                scheduler);

        ClaimWatch claimWatch = new ClaimWatch(
                minions,
                () -> types,
                claims,
                view,
                items,
                audit,
                built,
                plugin.getServer(),
                scheduler,
                () -> settings.current().claims().refundOnClaimLost());
        Duration claimPeriod = Duration.ofSeconds(settings.current().claims().checkIntervalSeconds());
        tasks.add(scheduler.asyncTimer(claimPeriod, claimPeriod, handle -> claimWatch.sweep()));

        plugin.getServer()
                .getPluginManager()
                .registerEvents(
                        Objects.requireNonNull(positions, "the register is built before the listeners are"), plugin);
        plugin.getServer().getPluginManager().registerEvents(world, plugin);
        plugin.getServer().getPluginManager().registerEvents(clicks, plugin);
        plugin.getServer().getPluginManager().registerEvents(viewers, plugin);

        Duration refresh = ONE_TICK.multipliedBy(settings.current().render().refreshTicks());
        tasks.add(scheduler.asyncTimer(refresh, refresh, handle -> viewers.sweep()));
    }

    private void registerPlaceholders(
            Scheduler scheduler,
            MenuSnapshots snapshots,
            SqlMinionRepository minions,
            SqlLedger ledger,
            SqlSlotGrants grants,
            MinionStatus status,
            Messages built) {
        OwnerFacts owners = new OwnerFacts();
        this.owners = owners;
        OwnerSweep sweep = new OwnerSweep(owners, minions, grants, ledger);
        Duration period = ONE_TICK.multipliedBy(settings.current().placeholderRefreshTicks());
        tasks.add(scheduler.asyncTimer(period, period, handle -> sweep.sweep()));

        PlaceholderRegistry registry = new PlaceholderRegistry();
        registry.fallback(new MinionPlaceholders(
                owners, snapshots, () -> types, status, () -> settings.current().limits(), built));
        this.unpublish = PlaceholderExpansions.registered(
                        MinionPlaceholders.IDENTIFIER,
                        registry,
                        plugin.getPluginMeta().getVersion(),
                        "UXPLIMA")
                .orElse(null);
    }

    private Claims detectClaims() {
        ClaimProvidersConfig config = new ClaimProvidersConfig(
                settings.current().claims().disabledProviders(), ClaimProvidersConfig.CombineMode.ANY_LAND);
        ClaimProvider provider =
                ClaimProviders.detectAll(config, plugin, plugin.getServer(), Log.of(plugin.getLogger()));
        return new SeamClaims(provider, plugin.getServer());
    }

    private PriceChain priceChain(Path dataFolder) {
        List<Prices> sources = new ArrayList<>();
        for (String name : settings.current().priceSources()) {
            switch (name.toLowerCase(Locale.ROOT)) {
                case ShopPrices.ID -> sources.add(new ShopPrices(plugin.getServer()));
                case FilePrices.ID -> sources.add(FilePrices.load(dataFolder.resolve("prices.conf")));
                default ->
                    plugin.getSLF4JLogger()
                            .warn("prices.sources names '{}', and this plugin has no source by that name.", name);
            }
        }
        return new PriceChain(sources);
    }

    private Destinations.Rule ruleOf(Destination destination) {
        PluginSettings.DestinationSetting setting = settings.current().destination(destination);
        return new Destinations.Rule(setting.enabled(), setting.permission());
    }

    private void takeThePlaceholdersDown() {
        if (unpublish != null) {
            unpublish.run();
            unpublish = null;
        }
    }

    void shutdown() {
        takeThePlaceholdersDown();
        if (uninstallTextInput != null) {
            uninstallTextInput.run();
            uninstallTextInput = null;
        }
        if (anvil != null) {
            anvil.uninstall();
            anvil = null;
        }
        editor = null;
        forgetTheSeams();
        stopWhatRuns();
        forgetWhatWasDrawn();
        saveChoices();
        store = null;
        if (database != null) {
            database.close();
            database = null;
        }
        menu = null;
    }

    private void forgetTheSeams() {
        ItemConfig.forgetItemSource();
        ContentNames.forgetEverything();
        Operands.forgetEverything();
        plugin.getServer().getServicesManager().unregister(MinionJobs.class, customJobs);
    }

    private void stopWhatRuns() {
        for (TaskHandle task : tasks) {
            task.cancel();
        }
        tasks.clear();
    }

    private void forgetWhatWasDrawn() {
        if (holograms != null) {
            holograms.forgetAll();
            holograms = null;
        }
        if (snapshots != null) {
            snapshots.forgetAll();
            snapshots = null;
        }
        if (owners != null) {
            owners.forgetAll();
            owners = null;
        }
        if (standing != null) {
            standing.forgetAll();
            standing = null;
        }
        if (menuClicks != null) {
            menuClicks.uninstall();
            menuClicks = null;
        }
    }

    private void saveChoices() {
        FilePlayerLanguages open = store;
        if (open == null || !open.dirty()) {
            return;
        }
        try {
            open.save();
        } catch (RuntimeException unwritable) {
            plugin.getSLF4JLogger().warn("Cannot write the language store.", unwritable);
        }
    }

    private void registerCommands(
            Scheduler scheduler,
            CommandLane lane,
            Messages built,
            LanguageChoices choices,
            MinionMenu window,
            SqlMinionRepository minions,
            MinionItems items,
            PacketMinionView view,
            SqlLedger ledger,
            SqlSlotGrants grants,
            SqlAuditTrail audit,
            SqlTrustList trust,
            MinionConsume consuming,
            Migrations migrations,
            Path dataFolder) {
        ConfiguredCommands commands =
                ConfiguredCommands.load(plugin.getDataFolder().toPath().resolve("commands.conf"));
        ParamResolvers resolvers = ParamResolvers.withDefaults()
                .messages(CommandMessages.fromCatalogue(built))
                .replacer(FromConfig.class, commands.replacer())
                .suggestions(LanguageSuggestions.KEY, new LanguageSuggestions(choices));

        EarningsReport earnings = new EarningsReport(
                built, ledger, () -> types, () -> settings.current().ledger().reportLines());

        if (commands.isEnabled(MinionsCommand.KEY, "minions")) {
            AnnotatedCommands.register(
                    plugin,
                    new MinionsCommand(settings, built, choices, window, minions, earnings, trust, consuming, lane),
                    resolvers,
                    scheduler);
        }
        if (commands.isEnabled(AdminCommand.KEY, "uxmminions")) {
            AnnotatedCommands.register(
                    plugin,
                    new AdminCommand(
                            settings,
                            built,
                            plugin.getPluginMeta().getVersion(),
                            plugin.getServer(),
                            window,
                            minions,
                            () -> types,
                            items,
                            view,
                            grants,
                            audit,
                            earnings,
                            migrations,
                            dataFolder,
                            editor,
                            lane,
                            this::healthChecks),
                    resolvers,
                    scheduler);
        }
    }

    private void pruneOldRows(SqlLedger ledger, SqlAuditTrail audit) {
        ledger.prune(Duration.ofDays(settings.current().ledger().retentionDays()));
        audit.prune(Duration.ofDays(settings.current().audit().retentionDays()));
    }

    private Set<Locale> foundLocales() {
        return languages.locales();
    }

    private Languages readLanguages() {
        return Languages.load(
                plugin.getDataFolder().toPath().resolve(MESSAGES),
                settings.current().defaultLocale(),
                getClass().getClassLoader(),
                MESSAGES);
    }

    private List<com.uxplima.uxmlib.health.HealthCheck> healthChecks() {
        MinionMenu drawn = this.menu;
        MinionsDatabase opened = this.database;
        MinionTypes read = this.types;
        WalletPayouts money = this.payouts;
        Claims land = this.claimSeam;
        return List.of(
                PluginHealth.storage(
                        () -> opened != null && opened.database().ping(),
                        () -> opened == null ? "not open" : opened.describe()),
                PluginHealth.types(() -> read == null ? 0 : read.size(), () -> contentRefusals),
                PluginHealth.economy(() -> money != null && money.available()),
                PluginHealth.claims(() -> land != null && land.installed()),
                PluginHealth.windows(() -> drawn == null ? 0 : drawn.registered()),
                PluginHealth.placeholders(() -> unpublish != null));
    }

    private void readContent() {
        Path dataFolder = plugin.getDataFolder().toPath();
        TypeFiles.Loaded read = TypeFiles.load(dataFolder.resolve(TYPES));
        this.types = read.types();
        this.blocks = read.blocks();
        FuelFiles.Loaded burnable = FuelFiles.load(dataFolder.resolve("fuel.conf"));
        this.fuel = new FuelPolicy(settings.current().fuelEnabled(), burnable.tiers());
        SkinFiles.Loaded suits = SkinFiles.load(dataFolder.resolve("skins.conf"));
        this.skins = suits.skins();

        int refused = read.problems().size()
                + burnable.problems().size()
                + suits.problems().size();
        this.contentRefusals = refused;
        for (String problem : read.problems()) {
            plugin.getSLF4JLogger().warn(problem);
        }
        for (String problem : burnable.problems()) {
            plugin.getSLF4JLogger().warn(problem);
        }
        for (String problem : suits.problems()) {
            plugin.getSLF4JLogger().warn(problem);
        }
    }

    private void reportLanguageProblems() {
        for (String problem : languages.problems()) {
            plugin.getSLF4JLogger().warn(problem);
        }
    }

    private Styler styler() {
        if (styler == null) {
            styler = new Styler(loadTheme());
        }
        return styler;
    }

    private Theme loadTheme() {
        Path dataFolder = plugin.getDataFolder().toPath();
        try {
            return ThemeFiles.load(ThemeFiles.shared(dataFolder, THEME_FOLDER), ThemeFiles.own(dataFolder));
        } catch (ConfigurateException | IllegalArgumentException unreadableTheme) {
            plugin.getSLF4JLogger().warn("Cannot read theme.conf. The shipped palette is used.", unreadableTheme);
            return Theme.defaults();
        }
    }

    private MessageCatalog styledCatalog() {
        Map<Locale, Map<String, String>> entries = languages.entries();
        return styler().style(
                        languages.catalog(),
                        List.of(Keys.values()),
                        entries,
                        settings.current().defaultLocale());
    }

    private void reportEconomy() {
        MinionsWallet held = wallet;
        PriceChain chain = prices;
        if (held == null || chain == null) {
            return;
        }
        String currency = settings.current().economy().currency();
        List<String> sources = chain.availableSources();
        String priced = sources.isEmpty() ? "no price source" : String.join(", ", sources);
        Optional<String> problem = held.problemWith(currency);
        if (problem.isPresent()) {
            plugin.getSLF4JLogger()
                    .warn(
                            "economy.currency {} A minion will fill up and stop, because nothing can be paid for what"
                                    + " it produced. Prices come from: {}.",
                            problem.get(),
                            priced);
            return;
        }
        plugin.getSLF4JLogger().info("Selling minions are paid in {}. Prices come from: {}.", currency, priced);
    }

    private void reload() {
        if (messages == null) {
            return;
        }
        this.languages = readLanguages();
        ContentLines.use(languages.entries(), settings.current().defaultLocale());
        reportLanguageProblems();
        readContent();
        reportEconomy();
        styler().reload(loadTheme());
        messages.reload(styledCatalog());
        if (menu != null) {
            menu.reload();
        }
    }

    private void mergeShippedConfig(Path dataFolder) {
        Path file = dataFolder.resolve("config.conf");
        if (!Files.isRegularFile(file)) {
            return;
        }
        try {
            if (PluginSettings.bringUpToDate(file, getClass().getClassLoader())) {
                plugin.getSLF4JLogger()
                        .info("config.conf has the keys this release adds. Nothing you wrote changed, and the"
                                + " file as it was is in backups/.");
            }
        } catch (RuntimeException unreadable) {
            plugin.getSLF4JLogger().warn("config.conf could not be brought up to date: {}", unreadable.getMessage());
        }
    }

    private void splitFeatureFiles(Path dataFolder) {
        try {
            List<String> moved = FeatureFiles.moveOut(dataFolder.resolve("config.conf"), PluginSettings.FEATURE_FILES);
            if (!moved.isEmpty()) {
                plugin.getSLF4JLogger()
                        .info("Moved these settings out of config.conf into their own files: {}.", moved);
            }
            for (String block : PluginSettings.FEATURE_FILES) {
                saveIfAbsent(dataFolder, FeatureFiles.file(block));
            }
            List<String> added = FeatureFiles.bringUpToDate(
                    dataFolder, PluginSettings.FEATURE_FILES, getClass().getClassLoader());
            if (!added.isEmpty()) {
                plugin.getSLF4JLogger()
                        .info(
                                "{} have the keys this release adds. Nothing you wrote changed, and each file as it"
                                        + " was is in backups/.",
                                added);
            }
        } catch (RuntimeException unreadable) {
            plugin.getSLF4JLogger()
                    .warn("The feature files could not be brought up to date: {}", unreadable.getMessage());
        }
    }

    private void extractDefaults(Path dataFolder) {
        boolean firstRun = !Files.isRegularFile(dataFolder.resolve("config.conf"));
        saveIfAbsent(dataFolder, "config.conf");
        mergeShippedConfig(dataFolder);
        splitFeatureFiles(dataFolder);
        saveIfAbsent(dataFolder, "commands.conf");
        saveIfAbsent(dataFolder, "fuel.conf");
        saveIfAbsent(dataFolder, "skins.conf");
        saveIfAbsent(dataFolder, "prices.conf");
        for (String type : List.of(
                "miner",
                "lumberjack",
                "farmer",
                "fisher",
                "slayer",
                "collector",
                "feeder",
                "seller",
                "spawner",
                "healer")) {
            saveIfAbsent(dataFolder, TYPES + "/" + type + ".conf");
        }
        for (String window : List.of(
                "panel",
                "my-minions",
                "storage",
                "upgrade",
                "fuel",
                "skin",
                "trusted",
                "store",
                "admin",
                "pocket",
                MinionMenu.PICKUP,
                MinionMenu.EDITOR)) {
            saveIfAbsent(dataFolder, "menus/" + window + ".conf");
        }
        saveIfAbsent(dataFolder, EditorLayouts.TYPE_FILE);
        saveIfAbsent(dataFolder, EditorLayouts.LIST_FILE);
        saveSharedTheme(dataFolder);
        reportCorrectedLines(
                LanguageFileUpdates.bringUpToDate(getClass().getClassLoader(), MESSAGES, dataFolder.resolve(MESSAGES)));
        if (firstRun) {
            announceMigration();
        }
    }

    private void announceMigration() {
        plugin.getLogger().info("Coming from another minion plugin? One command carries your minions across:");
        plugin.getLogger().info("  /uxmminions migrate jetsminions");
        plugin.getLogger().info("  /uxmminions migrate litminions");
        plugin.getLogger().info("Their files are read and never written, so nothing is lost if you change your mind.");
    }

    private void saveSharedTheme(Path dataFolder) {
        Path shared = ThemeFiles.shared(dataFolder, THEME_FOLDER);
        if (Files.isRegularFile(shared)) {
            return;
        }
        try (InputStream shipped = plugin.getResource("theme.conf")) {
            if (shipped == null) {
                return;
            }
            Path folder = shared.getParent();
            if (folder != null) {
                Files.createDirectories(folder);
            }
            Files.copy(shipped, shared);
        } catch (IOException unwritable) {
            plugin.getSLF4JLogger()
                    .warn("Cannot write the theme to {}. The shipped palette is used.", shared, unwritable);
        }
    }

    private void saveIfAbsent(Path dataFolder, String resource) {
        if (Files.isRegularFile(dataFolder.resolve(resource))) {
            return;
        }
        plugin.saveResource(resource, false);
    }

    private static @Nullable ItemStack materialTool(String material) {
        Material known = Material.matchMaterial(material);
        return known == null ? null : new ItemStack(known);
    }

    private void reportCorrectedLines(LanguageFileUpdates.Report report) {
        if (!report.updated().isEmpty()) {
            plugin.getSLF4JLogger()
                    .info(
                            "Corrected {} language lines nobody had changed: {}",
                            report.updated().size(),
                            report.updated());
        }
    }
}
