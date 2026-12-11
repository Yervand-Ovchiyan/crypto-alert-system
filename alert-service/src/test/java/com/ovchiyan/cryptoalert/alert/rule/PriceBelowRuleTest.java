package com.ovchiyan.cryptoalert.alert.rule;

import static com.ovchiyan.cryptoalert.alert.rule.PriceEvents.price;
import static org.assertj.core.api.Assertions.assertThat;

import com.ovchiyan.cryptoalert.common.event.RuleType;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class PriceBelowRuleTest {

    private final PriceBelowRule rule = new PriceBelowRule(new BigDecimal("1400"));

    @Test
    void firesWhenPriceEqualsThreshold() {
        assertThat(rule.check(price("ETH", "1400.00", "1446.50"))).isPresent();
    }

    @Test
    void firesWhenPriceIsBelowThreshold() {
        assertThat(rule.check(price("ETH", "1398.40", "1446.50")))
                .contains("ETH fell below $1,400.00. Now $1,398.40.");
    }

    @Test
    void doesNotFireOneCentAboveThreshold() {
        assertThat(rule.check(price("ETH", "1400.01", "1446.50"))).isEmpty();
    }

    @Test
    void typeIsPriceBelow() {
        assertThat(rule.type()).isEqualTo(RuleType.PRICE_BELOW);
    }
}
