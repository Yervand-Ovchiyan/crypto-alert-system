package com.ovchiyan.cryptoalert.alert.rule;

import com.ovchiyan.cryptoalert.common.event.PriceUpdatedEvent;
import com.ovchiyan.cryptoalert.common.event.RuleType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;

/**
 * Pattern: Strategy (concrete strategy).
 * Fires when the price has dropped at least threshold percent from the 60 minute high.
 * Why: the drop math, the only rule that needs the window high, stays in this one class.
 */
public record PercentDropRule(BigDecimal threshold) implements AlertRule {

    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");

    @Override
    public RuleType type() {
        return RuleType.PERCENT_DROP;
    }

    @Override
    public Optional<String> check(PriceUpdatedEvent event) {
        BigDecimal dropPercent = dropPercent(event.windowHigh(), event.price());
        if (dropPercent.compareTo(threshold) < 0) {
            return Optional.empty();
        }
        return Optional.of(event.symbol() + " dropped " + dropPercent.toPlainString() + "% from its "
                + event.windowMinutes() + " minute high of " + MoneyText.of(event.windowHigh())
                + ". Now " + MoneyText.of(event.price()) + ".");
    }

    /**
     * windowHigh minus price, times 100, divided by windowHigh, rounded to 2 decimals half up.
     * Multiplying first keeps the math exact until the one rounding step.
     */
    static BigDecimal dropPercent(BigDecimal windowHigh, BigDecimal price) {
        return windowHigh.subtract(price).multiply(ONE_HUNDRED).divide(windowHigh, 2, RoundingMode.HALF_UP);
    }
}
