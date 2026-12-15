package com.uxplima.minions.domain.work;

public enum WorkDecision {
    WORK,

    OWNER_OFFLINE,

    CHUNK_UNLOADED,

    NOT_DUE,

    NO_FUEL,

    OUTPUT_FULL,

    DESTINATION_NOT_ALLOWED,

    SELL_NO_PRICES,

    SELL_NO_PAYOUT,

    TOOL_WORN;

    public boolean works() {
        return this == WORK;
    }

    public String statusPath() {
        return name().toLowerCase(java.util.Locale.ROOT).replace('_', '-');
    }
}
