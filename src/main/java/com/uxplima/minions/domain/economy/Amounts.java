package com.uxplima.minions.domain.economy;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class Amounts {

    private static final int DECIMALS = 2;

    private Amounts() {}

    public static String of(double amount) {
        return BigDecimal.valueOf(amount)
                .setScale(DECIMALS, RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .toPlainString();
    }
}
