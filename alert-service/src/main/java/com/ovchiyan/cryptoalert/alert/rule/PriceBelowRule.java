package com.ovchiyan.cryptoalert.alert.rule;

import com.ovchiyan.cryptoalert.common.event.PriceUpdatedEvent;
import com.ovchiyan.cryptoalert.common.event.RuleType;
import java.math.BigDecimal;
import java.util.Optional;

/**
 * Pattern: Strategy (concrete strategy).
 * Fires when the price is at or below the threshold.
 * Why: the "below" check and its message live in one small class.
 */
public record PriceBelowRule(BigDecimal threshold) implements AlertRule {

    @Override
    public RuleType type() {
        return RuleType.PRICE_BELOW;
    }

    @Override
    public Optional<String> check(PriceUpdatedEvent event) {
        if (event.price().compareTo(threshold) > 0) {
            return Optional.empty();
        }
        return Optional.of(event.symbol() + " fell below " + MoneyText.of(threshold)
                + ". Now " + MoneyText.of(event.price()) + ".");
    }
}
