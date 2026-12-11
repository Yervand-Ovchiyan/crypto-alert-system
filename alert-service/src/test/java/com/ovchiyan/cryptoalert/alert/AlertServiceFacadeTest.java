package com.ovchiyan.cryptoalert.alert;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ovchiyan.cryptoalert.alert.rule.AlertRuleFactory;
import com.ovchiyan.cryptoalert.common.event.AlertTriggeredEvent;
import com.ovchiyan.cryptoalert.common.event.PriceSource;
import com.ovchiyan.cryptoalert.common.event.PriceUpdatedEvent;
import com.ovchiyan.cryptoalert.common.event.RuleType;
import com.ovchiyan.cryptoalert.common.messaging.EventPublisher;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

/** Checks that the AlertService facade hands work to the rule factory and the event publisher. */
@SpringBootTest
@ActiveProfiles("test")
class AlertServiceFacadeTest {

    @MockitoBean
    RabbitTemplate rabbitTemplate;

    @MockitoBean
    Clock clock;

    @MockitoSpyBean
    AlertRuleFactory ruleFactory;

    @MockitoSpyBean
    EventPublisher eventPublisher;

    @Autowired
    AlertService alertService;

    private final Instant now = Instant.parse("2026-12-10T12:00:00Z");

    @BeforeEach
    void setUp() {
        when(clock.instant()).thenReturn(now);
        alertService.listAlerts().forEach(alert -> alertService.deleteAlert(alert.id()));
    }

    @Test
    void createAsksTheFactoryForTheRule() {
        alertService.createAlert(new CreateAlertRequest("sol", "price_above", new BigDecimal("60")));

        verify(ruleFactory).fromRequest("price_above", new BigDecimal("60"));
    }

    @Test
    void evaluateBuildsTheSavedRuleThroughTheFactory() {
        alertService.createAlert(new CreateAlertRequest("SOL", "PRICE_ABOVE", new BigDecimal("60")));
        clearInvocations(ruleFactory);

        alertService.evaluate(price("59"));

        verify(ruleFactory).create(eq(RuleType.PRICE_ABOVE), any(BigDecimal.class));
    }

    @Test
    void firedRulePublishesOneAlertEventToTheAlertsExchange() {
        AlertResponse alert = alertService.createAlert(new CreateAlertRequest("SOL", "PRICE_ABOVE", new BigDecimal("60")));

        alertService.evaluate(price("60.15"));

        verify(eventPublisher).publish(eq("crypto.alerts"), eq("alert.triggered.SOL"), any(AlertTriggeredEvent.class));
        assertThat(alertService.getAlert(alert.id()).state()).isEqualTo(AlertState.TRIGGERED);
    }

    @Test
    void ruleThatDoesNotMatchPublishesNothing() {
        alertService.createAlert(new CreateAlertRequest("SOL", "PRICE_ABOVE", new BigDecimal("60")));

        alertService.evaluate(price("59.99"));

        verify(eventPublisher, never()).publish(any(), any(), any());
    }

    @Test
    void notAllowedActionComesFromTheStateAsA409Exception() {
        AlertResponse alert = alertService.createAlert(new CreateAlertRequest("SOL", "PRICE_ABOVE", new BigDecimal("60")));

        assertThatThrownBy(() -> alertService.rearm(alert.id()))
                .isInstanceOf(AlertStateException.class);
    }

    private PriceUpdatedEvent price(String price) {
        return new PriceUpdatedEvent(UUID.randomUUID(), "SOL", new BigDecimal(price), "USD", new BigDecimal(price),
                60, PriceSource.SAMPLE, now);
    }
}
