package com.ovchiyan.cryptoalert.alert.rule;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ovchiyan.cryptoalert.alert.InvalidAlertException;
import com.ovchiyan.cryptoalert.common.event.RuleType;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class AlertRuleFactoryTest {

    private final AlertRuleFactory factory = new AlertRuleFactory();

    @Test
    void priceAboveBuildsPriceAboveRule() {
        assertThat(factory.fromRequest("PRICE_ABOVE", new BigDecimal("60")))
                .isEqualTo(new PriceAboveRule(new BigDecimal("60")));
    }

    @Test
    void priceBelowBuildsPriceBelowRule() {
        assertThat(factory.fromRequest("PRICE_BELOW", new BigDecimal("1400")))
                .isEqualTo(new PriceBelowRule(new BigDecimal("1400")));
    }

    @Test
    void percentDropBuildsPercentDropRule() {
        assertThat(factory.fromRequest("PERCENT_DROP", BigDecimal.ONE)).isEqualTo(new PercentDropRule(BigDecimal.ONE));
    }

    @Test
    void typeTextIsCaseInsensitive() {
        assertThat(factory.fromRequest("percent_drop", BigDecimal.ONE)).isInstanceOf(PercentDropRule.class);
    }

    @Test
    void savedAlertTypeBuildsTheSameRule() {
        assertThat(factory.create(RuleType.PRICE_BELOW, new BigDecimal("1400")))
                .isEqualTo(new PriceBelowRule(new BigDecimal("1400")));
    }

    @Test
    void unknownTypeIsRejected() {
        assertThatThrownBy(() -> factory.fromRequest("PRICE_SIDEWAYS", BigDecimal.ONE))
                .isInstanceOf(InvalidAlertException.class)
                .hasMessageContaining("PRICE_SIDEWAYS");
    }

    @Test
    void missingTypeIsRejected() {
        assertThatThrownBy(() -> factory.fromRequest(null, BigDecimal.ONE)).isInstanceOf(InvalidAlertException.class);
    }

    @Test
    void missingThresholdIsRejected() {
        assertThatThrownBy(() -> factory.fromRequest("PRICE_ABOVE", null)).isInstanceOf(InvalidAlertException.class);
    }

    @Test
    void zeroOrNegativeThresholdIsRejectedForEveryType() {
        for (RuleType type : RuleType.values()) {
            assertThatThrownBy(() -> factory.create(type, BigDecimal.ZERO)).isInstanceOf(InvalidAlertException.class);
            assertThatThrownBy(() -> factory.create(type, new BigDecimal("-1")))
                    .isInstanceOf(InvalidAlertException.class);
        }
    }

    @Test
    void percentDropAbove100IsRejected() {
        assertThatThrownBy(() -> factory.fromRequest("PERCENT_DROP", new BigDecimal("100.01")))
                .isInstanceOf(InvalidAlertException.class)
                .hasMessageContaining("at most 100");
    }

    @Test
    void percentDropOf100IsAllowed() {
        assertThat(factory.fromRequest("PERCENT_DROP", new BigDecimal("100"))).isInstanceOf(PercentDropRule.class);
    }

    @Test
    void priceRulesAbove100AreAllowed() {
        assertThat(factory.fromRequest("PRICE_ABOVE", new BigDecimal("50000"))).isInstanceOf(PriceAboveRule.class);
    }
}
