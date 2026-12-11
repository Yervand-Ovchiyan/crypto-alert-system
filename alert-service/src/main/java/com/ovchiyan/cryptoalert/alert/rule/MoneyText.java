package com.ovchiyan.cryptoalert.alert.rule;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/** Dollar text for alert messages, for example $50,500.00. */
final class MoneyText {

    private MoneyText() {
    }

    static String of(BigDecimal amount) {
        // DecimalFormat is not thread safe, so each call makes its own.
        DecimalFormat format = new DecimalFormat("$#,##0.00", DecimalFormatSymbols.getInstance(Locale.US));
        format.setRoundingMode(RoundingMode.HALF_UP);
        return format.format(amount);
    }
}
