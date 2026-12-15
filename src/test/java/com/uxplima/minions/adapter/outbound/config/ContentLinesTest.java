package com.uxplima.minions.adapter.outbound.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import com.uxplima.uxmlib.config.HoconConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ContentLinesTest {

    private static final Locale TURKISH = Locale.forLanguageTag("tr");

    @TempDir
    Path folder;

    @AfterEach
    void forgetTheLines() {
        ContentLines.use(Map.of(), Locale.ENGLISH);
    }

    private HoconConfig file(String text) throws IOException {
        Path file = Files.createTempFile(folder, "content", ".conf");
        Files.writeString(file, text);
        return HoconConfig.load(file);
    }

    private static Map<Locale, String> names(HoconConfig config) {
        return ContentLines.names(config.nodeAt("name"), Locale::forLanguageTag);
    }

    @Test
    void aNameThatPointsAtALineReadsThatLineInEachLanguage() throws IOException {
        ContentLines.use(
                Map.of(
                        Locale.ENGLISH,
                        Map.of("content.types.miner.display-name", "Miner"),
                        TURKISH,
                        Map.of("content.types.miner.display-name", "Madenci")),
                Locale.ENGLISH);

        assertThat(names(file("name = \"@content.types.miner.display-name\"")))
                .containsEntry(TURKISH, "Madenci")
                .containsEntry(Locale.ENGLISH, "Miner");
    }

    @Test
    void aPlainNameIsTheDefaultLanguagesName() throws IOException {
        assertThat(names(file("name = \"@missing.line\""))).isEqualTo(Map.of(Locale.ENGLISH, "@missing.line"));
        assertThat(names(file("name = \"Miner\""))).isEqualTo(Map.of(Locale.ENGLISH, "Miner"));
    }

    @Test
    void aBlockPerLanguageStillReads() throws IOException {
        assertThat(names(file("name { en = \"Miner\", tr = \"Madenci\" }"))).containsEntry(TURKISH, "Madenci");
    }

    @Test
    void everyLineTheShippedContentNamesIsInEveryLanguage() throws IOException, URISyntaxException {
        Path shipped = Objects.requireNonNull(
                Path.of(Objects.requireNonNull(getClass().getResource("/config.conf"), "config.conf")
                                .toURI())
                        .getParent(),
                "resources");
        Pattern named = Pattern.compile("\"@([a-z0-9-]+(?:\\.[a-z0-9_-]+)+)\"");
        Set<String> keys = new TreeSet<>();
        try (Stream<Path> files = Files.walk(shipped)) {
            for (Path content : files.filter(each -> each.toString().endsWith(".conf"))
                    .filter(each -> !shipped.relativize(each).startsWith("messages"))
                    .toList()) {
                Matcher found = named.matcher(Files.readString(content));
                while (found.find()) {
                    keys.add(found.group(1));
                }
            }
        }
        assertThat(keys).contains("content.types.miner.display-name", "content.skins.skins.ember.name");
        for (String language : List.of("en", "tr", "de", "es", "fr", "pt", "ru")) {
            HoconConfig messages = HoconConfig.load(shipped.resolve("messages/messages_" + language + ".conf"));
            assertThat(keys)
                    .as("lines missing from messages_" + language)
                    .allSatisfy(key -> assertThat(
                                    messages.nodeAt((Object[]) key.split("\\.")).virtual())
                            .as(key)
                            .isFalse());
        }
    }
}
