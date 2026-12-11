package com.ovchiyan.cryptoalert.alert.rule;

import static com.ovchiyan.cryptoalert.alert.rule.PriceEvents.price;
import static org.assertj.core.api.Assertions.assertThat;

import com.ovchiyan.cryptoalert.common.event.RuleType;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class PercentDropRuleTest {

    private final PercentDropRule onePercent = new PercentDropRule(BigDecimal.ONE);

    @Test
    void firesWhenDropEqualsThreshold() {
        assertThat(onePercent.check(price("BTC", "99.00", "100.00"))).isPresent();
    }

    @Test
    void doesNotFireJustBelowThreshold() {
        assertThat(onePercent.check(price("BTC", "99.01", "100.00"))).isEmpty();
    }

    @Test
    void dropOf0995RoundsHalfUpTo100AndFires() {
        assertThat(PercentDropRule.dropPercent(new BigDecimal("1000"), new BigDecimal("990.05"))).isEqualTo("1.00");
        assertThat(onePercent.check(price("BTC", "990.05", "1000"))).isPresent();
    }

    @Test
    void dropOf0994RoundsDownTo099AndDoesNotFire() {
        assertThat(PercentDropRule.dropPercent(new BigDecimal("1000"), new BigDecimal("990.06"))).isEqualTo("0.99");
        assertThat(onePercent.check(price("BTC", "990.06", "1000"))).isEmpty();
    }

    @Test
    void priceAtTheHighIsAZeroDrop() {
        assertThat(PercentDropRule.dropPercent(new BigDecimal("47000"), new BigDecimal("47000"))).isEqualTo("0.00");
        assertThat(new PercentDropRule(new BigDecimal("0.01")).check(price("BTC", "47000", "47000"))).isEmpty();
    }

    @Test
    void sampleScriptStepSevenIsA128PercentDrop() {
        assertThat(onePercent.check(price("BTC", "46400.00", "47000")))
                .contains("BTC dropped 1.28% from its 60 minute high of $47,000.00. Now $46,400.00.");
    }

    @Test
    void messageShowsTheDropAndTheHigh() {
        PercentDropRule halfPercent = new PercentDropRule(new BigDecimal("0.5"));

        assertThat(halfPercent.check(price("BTC", "50000.00", "50500.00")))
                .contains("BTC dropped 0.99% from its 60 minute high of $50,500.00. Now $50,000.00.");
    }

    @Test
    void typeIsPercentDrop() {
        assertThat(onePercent.type()).isEqualTo(RuleType.PERCENT_DROP);
    }
}
