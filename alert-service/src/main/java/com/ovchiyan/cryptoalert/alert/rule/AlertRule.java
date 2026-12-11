package com.ovchiyan.cryptoalert.alert.rule;

import com.ovchiyan.cryptoalert.common.event.PriceUpdatedEvent;
import com.ovchiyan.cryptoalert.common.event.RuleType;
import java.math.BigDecimal;
import java.util.Optional;

/**
 * Pattern: Strategy (strategy).
 * One rule type's check: does this price event make the rule fire?
 * Why: each rule type has its own check, and a new type is one new class.
 */
public interface AlertRule {

    RuleType type();

    BigDecimal threshold();

    /** The alert message when this price makes the rule fire, or empty when it does not. */
    Optional<String> check(PriceUpdatedEvent event);
}
