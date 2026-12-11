package com.ovchiyan.cryptoalert.alert.rule;

import com.ovchiyan.cryptoalert.alert.InvalidAlertException;
import com.ovchiyan.cryptoalert.common.event.RuleType;
import java.math.BigDecimal;
import java.util.Locale;
import org.springframework.stereotype.Component;

/**
 * Pattern: Factory (simple factory).
 * Turns a rule type and threshold into the right AlertRule, and rejects bad input with a 400.
 * Why: this is the only place that picks a class by rule type, so the rest of the code never switches on it.
 */
@Component
public class AlertRuleFactory {

    private static final BigDecimal MAX_PERCENT = new BigDecimal("100");

    /** For a new rule from the REST API. The type is plain text there, so a bad value gets a clear message. */
    public AlertRule fromRequest(String type, BigDecimal threshold) {
        return create(parseType(type), threshold);
    }

    /** Builds the rule for a type and threshold. Used for new rules and for saved alerts. */
    public AlertRule create(RuleType type, BigDecimal threshold) {
        if (threshold == null || threshold.signum() <= 0) {
            throw new InvalidAlertException("Threshold must be above 0.");
        }
        return switch (type) {
            case PRICE_ABOVE -> new PriceAboveRule(threshold);
            case PRICE_BELOW -> new PriceBelowRule(threshold);
            case PERCENT_DROP -> percentDrop(threshold);
        };
    }

    private AlertRule percentDrop(BigDecimal threshold) {
        if (threshold.compareTo(MAX_PERCENT) > 0) {
            throw new InvalidAlertException("Threshold for PERCENT_DROP is a percent and must be at most 100.");
        }
        return new PercentDropRule(threshold);
    }

    private RuleType parseType(String type) {
        try {
            return RuleType.valueOf(String.valueOf(type).toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new InvalidAlertException("Unknown type '" + type
                    + "'. Use PRICE_ABOVE, PRICE_BELOW, or PERCENT_DROP.");
        }
    }
}
