package com.uxplima.minions.adapter.outbound;

import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import com.uxplima.uxmlib.health.HealthCheck;
import com.uxplima.uxmlib.health.HealthResult;

public final class PluginHealth {

    private PluginHealth() {}

    public static HealthCheck storage(BooleanSupplier answers, Supplier<String> where) {
        return check(
                "storage",
                () -> answers.getAsBoolean()
                        ? HealthResult.ok(where.get())
                        : HealthResult.fail(
                                "the storage did not answer: no minion, stock or bank can be read or written"));
    }

    public static HealthCheck types(IntSupplier read, IntSupplier refused) {
        return check("types", () -> {
            int found = read.getAsInt();
            int problems = refused.getAsInt();
            if (found == 0) {
                return HealthResult.fail("no minion type was read: nothing on this server can be placed");
            }
            return problems == 0
                    ? HealthResult.ok(found + " types read")
                    : HealthResult.warn(found + " types read and " + problems + " files were refused: see the console");
        });
    }

    public static HealthCheck economy(BooleanSupplier available) {
        return check(
                "economy",
                () -> available.getAsBoolean()
                        ? HealthResult.ok("an economy answered")
                        : HealthResult.warn("no economy answered: a seller minion pays nothing"));
    }

    public static HealthCheck claims(BooleanSupplier installed) {
        return check(
                "claims",
                () -> installed.getAsBoolean()
                        ? HealthResult.ok("a claim plugin answered")
                        : HealthResult.ok("no claim plugin is installed, so the land rules do nothing"));
    }

    public static HealthCheck windows(java.util.function.IntSupplier read) {
        return check("windows", () -> {
            int count = read.getAsInt();
            return count == 0
                    ? HealthResult.fail("no window was read: nothing this plugin draws can open")
                    : HealthResult.ok(count + " read");
        });
    }

    public static HealthCheck placeholders(java.util.function.BooleanSupplier published) {
        return check(
                "placeholders",
                () -> published.getAsBoolean()
                        ? HealthResult.ok("published")
                        : HealthResult.warn("PlaceholderAPI is not on this server, so our placeholders publish"
                                + " nothing: every other part of the plugin works"));
    }

    private static HealthCheck check(String name, Supplier<HealthResult> answer) {
        return new HealthCheck() {

            @Override
            public String name() {
                return name;
            }

            @Override
            public HealthResult check() {
                return answer.get();
            }
        };
    }
}
