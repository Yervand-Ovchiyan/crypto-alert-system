package com.ovchiyan.cryptoalert.alert.rule;

import static com.ovchiyan.cryptoalert.alert.rule.PriceEvents.price;
import static org.assertj.core.api.Assertions.assertThat;

import com.ovchiyan.cryptoalert.common.event.RuleType;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class PriceAboveRuleTest {

    private final PriceAboveRule rule = new PriceAboveRule(new BigDecimal("60"));

    @Test
    void firesWhenPriceEqualsThreshold() {
        assertThat(rule.check(price("SOL", "60.00", "60.00"))).isPresent();
    }

    @Test
    void firesWhenPriceIsAboveThreshold() {
        assertThat(rule.check(price("SOL", "60.15", "60.15"))).contains("SOL rose above $60.00. Now $60.15.");
    }

    @Test
    void doesNotFireOneCentBelowThreshold() {
        assertThat(rule.check(price("SOL", "59.99", "59.99"))).isEmpty();
    }

    @Test
    void messageUsesThousandsSeparators() {
        PriceAboveRule btc = new PriceAboveRule(new BigDecimal("50000"));

        assertThat(btc.check(price("BTC", "50123.456", "50123.456")))
                .contains("BTC rose above $50,000.00. Now $50,123.46.");
    }

    @Test
    void typeIsPriceAbove() {
        assertThat(rule.type()).isEqualTo(RuleType.PRICE_ABOVE);
    }
}
