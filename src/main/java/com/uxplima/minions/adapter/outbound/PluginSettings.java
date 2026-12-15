package com.uxplima.minions.adapter.outbound;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import com.uxplima.minions.domain.Destination;
import com.uxplima.minions.domain.MinionTypeId;
import com.uxplima.minions.domain.economy.LoopSwitches;
import com.uxplima.minions.domain.experience.ExperienceRule;
import com.uxplima.minions.domain.limit.LimitSettings;
import com.uxplima.minions.domain.tool.ToolBonus;
import com.uxplima.uxmlib.config.FeatureFiles;
import com.uxplima.uxmlib.config.HoconConfig;
import com.uxplima.uxmlib.packet.display.HologramAppearance;
import com.uxplima.uxmlib.packet.display.HologramAppearanceConfig;
import com.uxplima.uxmlib.storage.sql.StorageSettings;
import com.uxplima.uxmlib.text.language.LanguageSettings;
import org.jspecify.annotations.Nullable;

public final class PluginSettings {

    public static final List<String> FEATURE_FILES = List.of("hologram", "tool");

    private static final String[] OPERATOR_LISTS = {"limits.per-type", "smelting.overrides", "experience.per-material"};

    public static boolean bringUpToDate(Path file, ClassLoader resources) {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(resources, "resources");
        if (!Files.isRegularFile(file)) {
            return false;
        }
        return HoconConfig.load(file).mergeDefaults("config.conf", resources, OPERATOR_LISTS);
    }

    public record Render(
            int viewDistance,
            int refreshTicks,
            int menuRefreshTicks,
            boolean animation,
            boolean talk,
            int talkIntervalTicks,
            List<String> talkLines) {

        public Render {
            talkLines = List.copyOf(Objects.requireNonNull(talkLines, "talkLines"));
        }
    }

    public record Hologram(
            boolean enabled,
            double offsetY,
            int viewDistance,
            int updateIntervalTicks,
            List<String> lines,
            HologramAppearance appearance) {

        public Hologram(
                boolean enabled, double offsetY, int viewDistance, int updateIntervalTicks, List<String> lines) {
            this(enabled, offsetY, viewDistance, updateIntervalTicks, lines, HologramAppearance.defaults());
        }

        public Hologram {
            Objects.requireNonNull(appearance, "appearance");
            lines = List.copyOf(Objects.requireNonNull(lines, "lines"));
        }
    }

    public record DestinationSetting(boolean enabled, String permission) {

        public DestinationSetting {
            Objects.requireNonNull(permission, "permission");
        }

        public boolean isFree() {
            return permission.isBlank();
        }
    }

    public record Tool(boolean durability, boolean breaksWhenWornOut, ToolBonus enchantments) {

        public Tool {
            Objects.requireNonNull(enchantments, "enchantments");
        }

        public Tool(boolean durability, boolean breaksWhenWornOut) {
            this(durability, breaksWhenWornOut, ToolBonus.off());
        }
    }

    public record ClaimRules(
            boolean respectBuildPermission,
            boolean workInsideClaimOnly,
            boolean leaderBypass,
            boolean refundOnClaimLost,
            int checkIntervalSeconds,
            Set<String> disabledProviders) {

        public ClaimRules {
            disabledProviders = Set.copyOf(Objects.requireNonNull(disabledProviders, "disabledProviders"));
        }
    }

    public record Teleport(boolean enabled, double cost, int cooldownSeconds) {}

    public record AuditSettings(int retentionDays) {

        public AuditSettings {
            if (retentionDays < 0) {
                throw new IllegalArgumentException("a retention window is never negative, got: " + retentionDays);
            }
        }

        public static AuditSettings forever() {
            return new AuditSettings(0);
        }
    }

    public record LedgerSettings(boolean enabled, int retentionDays, int reportLines) {

        public LedgerSettings(boolean enabled, int retentionDays) {
            this(enabled, retentionDays, 10);
        }

        public LedgerSettings {
            if (reportLines < 1) {
                throw new IllegalArgumentException("a report prints at least one line, got: " + reportLines);
            }
        }
    }

    public record Economy(String currency, java.time.Duration treasuryWait) {

        public Economy {
            Objects.requireNonNull(currency, "currency");
            Objects.requireNonNull(treasuryWait, "treasuryWait");
            if (currency.isBlank()) {
                throw new IllegalArgumentException("economy.currency names the balance a sale pays into");
            }
            if (treasuryWait.isZero() || treasuryWait.isNegative()) {
                throw new IllegalArgumentException("economy.treasury-wait-ms must be positive, got: " + treasuryWait);
            }
        }

        public static Economy shipped() {
            return new Economy("exp", java.time.Duration.ofMillis(250L));
        }
    }

    public record Snapshot(
            LanguageSettings language,
            StorageSettings storage,
            int tickIntervalTicks,
            int actionsPerPass,
            Render render,
            int placeholderRefreshTicks,
            Hologram hologram,
            boolean fuelEnabled,
            Tool tool,
            ExperienceRule experience,
            Map<Destination, DestinationSetting> destinations,
            int chestMaxDistance,
            List<String> priceSources,
            boolean bankingEnabled,
            LoopSwitches loops,
            boolean consumeMinion,
            Map<String, String> smeltingOverrides,
            LimitSettings limits,
            String bypassPermission,
            ClaimRules claims,
            Teleport teleport,
            LedgerSettings ledger,
            AuditSettings audit,
            Map<String, List<String>> effects,
            boolean editorEnabled,
            Economy economy) {

        public Snapshot(
                LanguageSettings language,
                StorageSettings storage,
                int tickIntervalTicks,
                int actionsPerPass,
                Render render,
                int placeholderRefreshTicks,
                Hologram hologram,
                boolean fuelEnabled,
                Tool tool,
                ExperienceRule experience,
                Map<Destination, DestinationSetting> destinations,
                int chestMaxDistance,
                List<String> priceSources,
                boolean bankingEnabled,
                LoopSwitches loops,
                boolean consumeMinion,
                Map<String, String> smeltingOverrides,
                LimitSettings limits,
                String bypassPermission,
                ClaimRules claims,
                Teleport teleport,
                LedgerSettings ledger,
                Map<String, List<String>> effects) {
            this(
                    language,
                    storage,
                    tickIntervalTicks,
                    actionsPerPass,
                    render,
                    placeholderRefreshTicks,
                    hologram,
                    fuelEnabled,
                    tool,
                    experience,
                    destinations,
                    chestMaxDistance,
                    priceSources,
                    bankingEnabled,
                    loops,
                    consumeMinion,
                    smeltingOverrides,
                    limits,
                    bypassPermission,
                    claims,
                    teleport,
                    ledger,
                    AuditSettings.forever(),
                    effects,
                    true,
                    Economy.shipped());
        }

        public Snapshot {
            Objects.requireNonNull(economy, "economy");
            Objects.requireNonNull(language, "language");
            Objects.requireNonNull(storage, "storage");
            Objects.requireNonNull(render, "render");
            Objects.requireNonNull(hologram, "hologram");
            Objects.requireNonNull(tool, "tool");
            Objects.requireNonNull(experience, "experience");
            destinations = Map.copyOf(Objects.requireNonNull(destinations, "destinations"));
            priceSources = List.copyOf(Objects.requireNonNull(priceSources, "priceSources"));
            Objects.requireNonNull(loops, "loops");
            smeltingOverrides = Map.copyOf(Objects.requireNonNull(smeltingOverrides, "smeltingOverrides"));
            Objects.requireNonNull(limits, "limits");
            Objects.requireNonNull(bypassPermission, "bypassPermission");
            Objects.requireNonNull(claims, "claims");
            Objects.requireNonNull(teleport, "teleport");
            Objects.requireNonNull(ledger, "ledger");
            effects = Map.copyOf(Objects.requireNonNull(effects, "effects"));
        }

        public Locale defaultLocale() {
            return language.defaultLocale();
        }

        public DestinationSetting destination(Destination destination) {
            return destinations.getOrDefault(destination, new DestinationSetting(false, ""));
        }

        public List<String> effects(String key) {
            return effects.getOrDefault(key, List.of());
        }
    }

    private final Path file;

    private volatile Snapshot current;

    public PluginSettings(Path file) {
        this.file = Objects.requireNonNull(file, "file");
        this.current = read();
    }

    public Snapshot current() {
        return current;
    }

    private final List<Runnable> afterReload = new ArrayList<>();

    public void afterReload(Runnable action) {
        afterReload.add(Objects.requireNonNull(action, "action"));
    }

    public void reload() {
        this.current = read();
        for (Runnable action : afterReload) {
            action.run();
        }
    }

    private Snapshot read() {
        HoconConfig config = HoconConfig.load(file);
        FeatureFiles.readInto(
                config, Objects.requireNonNull(file.toAbsolutePath().getParent(), "folder"), FEATURE_FILES);
        return new Snapshot(
                language(config),
                storage(config),
                Math.max(1, config.getInt("tick.interval-ticks", 20)),
                Math.max(0, config.getInt("tick.max-actions-per-pass", 0)),
                render(config),
                Math.max(1, config.getInt("placeholders.refresh-ticks", 40)),
                hologram(config),
                config.getBoolean("fuel.enabled", true),
                tool(config),
                experience(config),
                destinations(config),
                Math.max(1, config.getInt("destinations.chest.max-distance", 5)),
                config.getList("prices.sources", String.class),
                config.getBoolean("banking.enabled", false),
                loops(config),
                config.getBoolean("upgrades.consume-minion", false),
                overrides(config, "smelting.overrides"),
                limits(config),
                config.getString("limits.bypass-permission", "uxmminions.limits.bypass"),
                claims(config),
                new Teleport(
                        config.getBoolean("teleport.enabled", true),
                        config.getDouble("teleport.cost", 0.0),
                        Math.max(0, config.getInt("teleport.cooldown-seconds", 5))),
                new LedgerSettings(
                        config.getBoolean("ledger.enabled", true),
                        Math.max(0, config.getInt("ledger.retention-days", 30)),
                        Math.max(1, config.getInt("ledger.report-lines", 10))),
                new AuditSettings(Math.max(0, config.getInt("audit.retention-days", 0))),
                effects(config),
                config.getBoolean("editor.enabled", true),
                economy(config));
    }

    private static Economy economy(HoconConfig config) {
        return new Economy(
                config.getString("economy.currency", "exp"),
                java.time.Duration.ofMillis(config.getLong("economy.treasury-wait-ms", 250L)));
    }

    private static LanguageSettings language(HoconConfig config) {
        return new LanguageSettings(
                localeOf(config.getString("language.default", "en"), Locale.ENGLISH),
                config.getBoolean("language.follow-client", true),
                forcedLocale(config.getString("language.force", "")));
    }

    private static StorageSettings storage(HoconConfig config) {
        return StorageSettings.read(config, "storage", "minions.db", "minions_");
    }

    private static Render render(HoconConfig config) {
        return new Render(
                Math.max(1, config.getInt("render.view-distance", 48)),
                Math.max(1, config.getInt("render.refresh-ticks", 40)),
                Math.max(1, config.getInt("render.menu-refresh-ticks", 20)),
                config.getBoolean("render.animation", true),
                config.getBoolean("render.talk", true),
                Math.max(1, config.getInt("render.talk-interval-ticks", 600)),
                config.getList("render.talk-lines", String.class));
    }

    private static Hologram hologram(HoconConfig config) {
        return new Hologram(
                config.getBoolean("hologram.enabled", true),
                config.getDouble("hologram.offset-y", 2.2),
                Math.max(1, config.getInt("hologram.view-distance", 24)),
                Math.max(1, config.getInt("hologram.update-interval-ticks", 20)),
                config.getList("hologram.lines", String.class),
                appearance(config));
    }

    private static HologramAppearance appearance(HoconConfig config) {
        return HologramAppearanceConfig.load(config.nodeAt("hologram", "appearance"));
    }

    private static Tool tool(HoconConfig config) {
        return new Tool(
                config.getBoolean("tool.durability", false),
                "break".equalsIgnoreCase(config.getString("tool.when-worn-out", "park")),
                toolBonus(config));
    }

    private static ToolBonus toolBonus(HoconConfig config) {
        String path = "tool.enchantments";
        return new ToolBonus(
                config.getBoolean(path + ".enabled", false),
                new ToolBonus.Yield(
                        config.getString(path + ".yield.enchantment", ""),
                        Math.max(0, config.getDouble(path + ".yield.extra-per-level", 0)),
                        clamped(config.getDouble(path + ".yield.chance", 0))),
                new ToolBonus.Speed(
                        config.getString(path + ".speed.enchantment", ""),
                        Math.max(0, config.getDouble(path + ".speed.per-level", 0)),
                        floor(config.getDouble(path + ".speed.floor", 1))),
                new ToolBonus.Wear(
                        config.getString(path + ".wear.enchantment", ""),
                        Math.max(0, config.getDouble(path + ".wear.skip-chance-per-level", 0))));
    }

    private static double clamped(double written) {
        return Math.min(1.0d, Math.max(0.0d, written));
    }

    private static double floor(double written) {
        return Math.min(1.0d, Math.max(0.01d, written));
    }

    private static ExperienceRule experience(HoconConfig config) {
        Map<String, Integer> perMaterial = new java.util.LinkedHashMap<>();
        for (String material : config.keys("experience.per-material")) {
            perMaterial.put(material, Math.max(0, config.getInt("experience.per-material." + material, 0)));
        }
        return new ExperienceRule(
                config.getBoolean("experience.enabled", false),
                Math.max(0, config.getInt("experience.per-action", 0)),
                perMaterial);
    }

    private static Map<Destination, DestinationSetting> destinations(HoconConfig config) {
        Map<Destination, DestinationSetting> settings = new EnumMap<>(Destination.class);
        for (Destination destination : Destination.values()) {
            String path = "destinations." + destination.id();
            settings.put(
                    destination,
                    new DestinationSetting(
                            config.getBoolean(path + ".enabled", true), config.getString(path + ".permission", "")));
        }
        return settings;
    }

    private static LoopSwitches loops(HoconConfig config) {
        return new LoopSwitches(
                config.getBoolean("loops.fuel-from-minion-output", false),
                config.getBoolean("loops.feeder-feeds-feeder", false),
                config.getBoolean("loops.slayer-paid-for-spawner-mob", false));
    }

    private static LimitSettings limits(HoconConfig config) {
        Map<MinionTypeId, Integer> perType = new LinkedHashMap<>();
        for (String key : config.keys("limits.per-type")) {
            perType.put(new MinionTypeId(key), config.getInt("limits.per-type." + key, Integer.MAX_VALUE));
        }
        return new LimitSettings(
                Math.max(1, config.getInt("limits.per-scope", 25)),
                perType,
                Math.max(1, config.getInt("limits.per-chunk", 8)),
                config.getBoolean("limits.whitelist", false),
                new LinkedHashSet<>(config.getList("limits.worlds", String.class)));
    }

    private static ClaimRules claims(HoconConfig config) {
        return new ClaimRules(
                config.getBoolean("claims.respect-build-permission", true),
                config.getBoolean("claims.work-inside-claim-only", true),
                config.getBoolean("claims.leader-bypass", true),
                "refund".equalsIgnoreCase(config.getString("claims.on-claim-lost", "refund")),
                Math.max(5, config.getInt("claims.check-interval-seconds", 60)),
                new LinkedHashSet<>(config.getList("claims.disabled-providers", String.class)));
    }

    private static Map<String, String> overrides(HoconConfig config, String path) {
        Map<String, String> written = new LinkedHashMap<>();
        for (String key : config.keys(path)) {
            written.put(key, config.getString(path + "." + key, ""));
        }
        return written;
    }

    private static Map<String, List<String>> effects(HoconConfig config) {
        Map<String, List<String>> written = new LinkedHashMap<>();
        for (String key : config.keys("effects")) {
            written.put(key, List.copyOf(config.getList("effects." + key, String.class)));
        }
        SHIPPED_EFFECTS.forEach(written::putIfAbsent);
        return written;
    }

    private static final Map<String, List<String>> SHIPPED_EFFECTS = Map.of(
            "refused", List.of("[sound] block.note_block.bass 1 1"),
            "upgraded", List.of("[sound] block.anvil.use 1 1"),
            "sold", List.of("[sound] entity.experience_orb.pickup 1 1"));

    private static @Nullable Locale forcedLocale(String tag) {
        return tag.isBlank() ? null : localeOf(tag, Locale.ENGLISH);
    }

    private static Locale localeOf(String tag, Locale fallback) {
        Locale locale = Locale.forLanguageTag(tag.trim().replace('_', '-'));
        return locale.getLanguage().isEmpty() ? fallback : locale;
    }
}
