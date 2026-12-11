package com.ovchiyan.cryptoalert.alert.rule;

import com.ovchiyan.cryptoalert.common.event.PriceUpdatedEvent;
import com.ovchiyan.cryptoalert.common.event.RuleType;
import java.math.BigDecimal;
import java.util.Optional;

/**
 * Pattern: Strategy (concrete strategy).
 * Fires when the price is at or above the threshold.
 * Why: the "above" check and its message live in one small class.
 */
public record PriceAboveRule(BigDecimal threshold) implements AlertRule {

    @Override
    public RuleType type() {
        return RuleType.PRICE_ABOVE;
    }

    @Override
    public Optional<String> check(PriceUpdatedEvent event) {
        if (event.price().compareTo(threshold) < 0) {
            return Optional.empty();
        }
        return Optional.of(event.symbol() + " rose above " + MoneyText.of(threshold)
                + ". Now " + MoneyText.of(event.price()) + ".");
    }
}
