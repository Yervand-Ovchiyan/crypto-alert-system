package com.ovchiyan.cryptoalert.alert;

import java.math.BigDecimal;

/** Number helpers for the alert service. */
public final class Decimals {

    private Decimals() {
    }

    /**
     * The database keeps 8 decimals, so 1 comes back as 1.00000000.
     * This drops the extra zeros without switching to scientific notation.
     */
    public static BigDecimal plain(BigDecimal value) {
        BigDecimal stripped = value.stripTrailingZeros();
        if (stripped.scale() < 0) {
            return stripped.setScale(0);
        }
        return stripped;
    }
}
