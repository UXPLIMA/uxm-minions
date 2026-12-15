package com.uxplima.minions.adapter.outbound.store;

import java.util.regex.Pattern;

import com.uxplima.uxmlib.storage.sql.StorageSettings;

public record Tables(String prefix) {

    private static final Pattern ALLOWED = Pattern.compile("^[A-Za-z0-9_]{0,32}$");

    public Tables {
        if (prefix == null) {
            throw new IllegalArgumentException("prefix must not be null");
        }
        if (!ALLOWED.matcher(prefix).matches()) {
            throw new IllegalArgumentException("table prefix must match " + ALLOWED.pattern() + ", got: " + prefix);
        }
    }

    public static Tables of(StorageSettings storage) {
        return new Tables(storage.tablePrefix());
    }

    public static Tables withDefaultPrefix() {
        return new Tables("minions_");
    }

    public String minion() {
        return prefix + "minion";
    }

    public String stock() {
        return prefix + "stock";
    }

    public String filter() {
        return prefix + "filter";
    }

    public String trust() {
        return prefix + "trust";
    }

    public String ledger() {
        return prefix + "ledger";
    }

    public String audit() {
        return prefix + "audit";
    }

    public String grant() {
        return prefix + "grant";
    }

    public String bank() {
        return prefix + "bank";
    }

    public String tool() {
        return prefix + "tool";
    }

    public String given() {
        return prefix + "given_tool";
    }

    public String stored() {
        return prefix + "stored";
    }
}
