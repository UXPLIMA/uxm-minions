package com.uxplima.minions.adapter.outbound.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

import com.uxplima.minions.api.MinionJobs;
import com.uxplima.minions.application.catalogue.MinionTypes;
import com.uxplima.minions.application.catalogue.UpgradeBlocks;
import com.uxplima.minions.domain.ArmourColour;
import com.uxplima.minions.domain.LevelCurve;
import com.uxplima.minions.domain.LootEntry;
import com.uxplima.minions.domain.MinionJob;
import com.uxplima.minions.domain.MinionLevel;
import com.uxplima.minions.domain.MinionType;
import com.uxplima.minions.domain.MinionTypeId;
import com.uxplima.minions.domain.Multiply;
import com.uxplima.minions.domain.experience.ExperienceOverride;
import com.uxplima.minions.domain.upgrade.LevelBlocks;
import com.uxplima.minions.domain.upgrade.Requirement;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;

public final class TypeFiles {

    public record Loaded(MinionTypes types, UpgradeBlocks blocks, List<String> problems) {

        public Loaded {
            Objects.requireNonNull(types, "types");
            Objects.requireNonNull(blocks, "blocks");
            problems = List.copyOf(Objects.requireNonNull(problems, "problems"));
        }
    }

    private TypeFiles() {}

    public static Loaded load(Path folder) {
        Objects.requireNonNull(folder, "folder");
        List<MinionType> types = new ArrayList<>();
        Map<MinionTypeId, List<LevelBlocks>> blocks = new HashMap<>();
        List<String> problems = new ArrayList<>();

        if (!Files.isDirectory(folder)) {
            problems.add("The types folder " + folder + " is not there, so no minion can be placed.");
            return new Loaded(MinionTypes.empty(), UpgradeBlocks.empty(), problems);
        }

        List<Path> files;
        try (Stream<Path> found = Files.list(folder)) {
            files = found.filter(path -> path.getFileName().toString().endsWith(".conf"))
                    .sorted()
                    .toList();
        } catch (IOException unreadable) {
            problems.add("Cannot list " + folder + ": " + unreadable.getMessage());
            return new Loaded(MinionTypes.empty(), UpgradeBlocks.empty(), problems);
        }

        for (Path file : files) {
            String slug = file.getFileName().toString().replace(".conf", "");
            try {
                MinionTypeId id = new MinionTypeId(slug);
                ConfigurationNode root =
                        HoconConfigurationLoader.builder().path(file).build().load();
                types.add(readType(id, root));
                blocks.put(id, readBlocks(root));
            } catch (ConfigurateException | RuntimeException broken) {
                problems.add("Cannot read the type file " + file.getFileName() + ": " + broken.getMessage());
            }
        }
        return new Loaded(new MinionTypes(types), new UpgradeBlocks(blocks), problems);
    }

    private static MinionType readType(MinionTypeId id, ConfigurationNode root) {
        String jobName = text(root, "job");
        MinionJob job = MinionJob.parse(jobName);
        String custom = customIdOf(job, jobName);
        String icon = text(root, "icon");
        int interval = root.node("action-interval").getInt(0);

        return new MinionType(
                id,
                job,
                namesIn(root),
                icon,
                interval,
                upperCased(root, "blacklist"),
                upperCased(root, "targets"),
                readLoot(root),
                new LevelCurve(readLevels(root)),
                readExperience(root.node("experience")),
                custom,
                lines(root, "effects"));
    }

    private static String customIdOf(MinionJob job, String jobName) {
        if (job != MinionJob.CUSTOM) {
            return "";
        }
        String custom = jobName.trim();
        if (!MinionJobs.isCustomId(custom)) {
            throw new IllegalArgumentException(
                    "a custom job id is namespaced, as your-plugin:harvester, got: " + jobName);
        }
        return custom;
    }

    private static Map<Locale, String> namesIn(ConfigurationNode root) {
        return ContentLines.names(root.node("display-name"), TypeFiles::localeOf);
    }

    private static List<LootEntry> readLoot(ConfigurationNode root) {
        List<LootEntry> table = new ArrayList<>();
        for (ConfigurationNode node : root.node("loot").childrenList()) {
            table.add(new LootEntry(
                    node.node("item").getString(""),
                    node.node("weight").getInt(1),
                    node.node("min").getInt(1),
                    node.node("max").getInt(node.node("min").getInt(1))));
        }
        return table;
    }

    private static ExperienceOverride readExperience(ConfigurationNode node) {
        if (node.virtual() || node.empty()) {
            return ExperienceOverride.none();
        }
        Map<String, Integer> perMaterial = new LinkedHashMap<>();
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                node.node("per-material").childrenMap().entrySet()) {
            perMaterial.put(
                    String.valueOf(entry.getKey()), Math.max(0, entry.getValue().getInt(0)));
        }
        ConfigurationNode enabled = node.node("enabled");
        ConfigurationNode perAction = node.node("per-action");
        return new ExperienceOverride(
                enabled.virtual() ? null : enabled.getBoolean(false),
                perAction.virtual() ? null : Math.max(0, perAction.getInt(0)),
                perMaterial);
    }

    private static List<MinionLevel> readLevels(ConfigurationNode root) {
        List<MinionLevel> levels = new ArrayList<>();
        for (ConfigurationNode node : root.node("levels").childrenList()) {
            ConfigurationNode armour = node.node("armour");
            levels.add(new MinionLevel(
                    node.node("level").getInt(0),
                    node.node("action-interval").getInt(0),
                    node.node("range").getInt(0),
                    node.node("storage").getInt(0),
                    node.node("smelt").getBoolean(false),
                    node.node("sell-multiplier").getDouble(1.0),
                    node.node("tax").getDouble(0.0),
                    node.node("held-item").getString(""),
                    new ArmourColour(
                            armour.node("red").getInt(0),
                            armour.node("green").getInt(0),
                            armour.node("blue").getInt(0)),
                    node.node("fuel-per-action").getInt(0),
                    readMultiply(node.node("multiply"))));
        }
        return levels;
    }

    private static Multiply readMultiply(ConfigurationNode node) {
        if (node.virtual() || node.empty()) {
            return Multiply.none();
        }
        return new Multiply(
                node.node("chance").getDouble(0.0), node.node("extra").getInt(1));
    }

    private static List<LevelBlocks> readBlocks(ConfigurationNode root) {
        List<LevelBlocks> blocks = new ArrayList<>();
        for (ConfigurationNode node : root.node("levels").childrenList()) {
            int level = node.node("level").getInt(0);
            List<Requirement> requirements = new ArrayList<>();
            for (ConfigurationNode entry : node.node("requirements").childrenList()) {
                requirements.add(readRequirement(entry));
            }
            List<String> rewards = new ArrayList<>();
            for (ConfigurationNode entry : node.node("rewards").childrenList()) {
                rewards.add(entry.getString(""));
            }
            blocks.add(new LevelBlocks(level, requirements, rewards));
        }
        return blocks;
    }

    private static Requirement readRequirement(ConfigurationNode entry) {
        String message = entry.node("message").getString("");
        if (!entry.node("money").virtual()) {
            return new Requirement.Money(entry.node("money").getString(""), message);
        }
        if (!entry.node("item").virtual()) {
            return new Requirement.Item(entry.node("item").getString(""), message);
        }
        if (!entry.node("placeholder").virtual()) {
            return new Requirement.Placeholder(entry.node("placeholder").getString(""), message);
        }
        if (!entry.node("permission").virtual()) {
            return new Requirement.Permission(entry.node("permission").getString(""), message);
        }
        if (!entry.node("actions").virtual()) {
            return new Requirement.Actions(entry.node("actions").getString(""), message);
        }
        throw new IllegalArgumentException("a requirement names one of money, item, placeholder, permission "
                + "or actions, and this one names " + entry.childrenMap().keySet());
    }

    private static List<String> lines(ConfigurationNode root, String path) {
        List<String> written = new ArrayList<>();
        for (ConfigurationNode node : root.node(path).childrenList()) {
            String line = node.getString("");
            if (!line.isBlank()) {
                written.add(line);
            }
        }
        return written;
    }

    private static Set<String> upperCased(ConfigurationNode root, String path) {
        Set<String> values = new LinkedHashSet<>();
        for (ConfigurationNode node : root.node(path).childrenList()) {
            String written = node.getString("");
            if (!written.isBlank()) {
                values.add(written.toUpperCase(Locale.ROOT));
            }
        }
        return values;
    }

    private static String text(ConfigurationNode root, String path) {
        String written = root.node(path).getString("");
        if (written.isBlank()) {
            throw new IllegalArgumentException("the file carries no " + path);
        }
        return written;
    }

    private static Locale localeOf(String tag) {
        Locale locale = Locale.forLanguageTag(tag.trim().replace('_', '-'));
        if (locale.getLanguage().isEmpty()) {
            throw new IllegalArgumentException("not a language tag: " + tag);
        }
        return locale;
    }
}
