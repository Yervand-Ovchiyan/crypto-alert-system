package com.ovchiyan.cryptoalert.alert;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ovchiyan.cryptoalert.common.MessagingNames;
import com.ovchiyan.cryptoalert.common.event.AlertTriggeredEvent;
import com.ovchiyan.cryptoalert.common.event.PriceSource;
import com.ovchiyan.cryptoalert.common.event.PriceUpdatedEvent;
import com.ovchiyan.cryptoalert.common.event.RuleType;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tools.jackson.databind.json.JsonMapper;

/**
 * AlertService through its public methods only, taken from the Spring test context.
 * RabbitTemplate is a mock, so published alert events are read back from it.
 */
@SpringBootTest
@ActiveProfiles("test")
class AlertServiceTest {

    @MockitoBean
    RabbitTemplate rabbitTemplate;

    @MockitoBean
    Clock clock;

    @Autowired
    AlertService alertService;

    @Autowired
    JsonMapper jsonMapper;

    private Instant now = Instant.parse("2026-12-10T12:00:00Z");

    @BeforeEach
    void setUp() {
        when(clock.instant()).thenAnswer(invocation -> now);
        for (AlertResponse alert : alertService.listAlerts()) {
            alertService.deleteAlert(alert.id());
        }
    }

    @Nested
    class PriceAboveRule {

        @Test
        void firesWhenPriceEqualsThreshold() {
            AlertResponse alert = create("SOL", "PRICE_ABOVE", "60");

            alertService.evaluate(price("SOL", "60.00", "60.00"));

            assertThat(stateOf(alert)).isEqualTo(AlertState.TRIGGERED);
        }

        @Test
        void firesWhenPriceIsAboveThreshold() {
            AlertResponse alert = create("SOL", "PRICE_ABOVE", "60");

            alertService.evaluate(price("SOL", "60.15", "60.15"));

            assertThat(stateOf(alert)).isEqualTo(AlertState.TRIGGERED);
        }

        @Test
        void doesNotFireOneCentBelowThreshold() {
            AlertResponse alert = create("SOL", "PRICE_ABOVE", "60");

            alertService.evaluate(price("SOL", "59.99", "59.99"));

            assertThat(stateOf(alert)).isEqualTo(AlertState.ACTIVE);
            assertThat(publishedAlerts()).isEmpty();
        }

        @Test
        void publishesPlainMessage() {
            create("SOL", "PRICE_ABOVE", "250");

            alertService.evaluate(price("SOL", "251.40", "251.40"));

            assertThat(publishedAlerts().get(0).message()).isEqualTo("SOL rose above $250.00. Now $251.40.");
        }
    }

    @Nested
    class PriceBelowRule {

        @Test
        void firesWhenPriceEqualsThreshold() {
            AlertResponse alert = create("ETH", "PRICE_BELOW", "1400");

            alertService.evaluate(price("ETH", "1400.00", "1446.50"));

            assertThat(stateOf(alert)).isEqualTo(AlertState.TRIGGERED);
        }

        @Test
        void doesNotFireOneCentAboveThreshold() {
            AlertResponse alert = create("ETH", "PRICE_BELOW", "1400");

            alertService.evaluate(price("ETH", "1400.01", "1446.50"));

            assertThat(stateOf(alert)).isEqualTo(AlertState.ACTIVE);
        }

        @Test
        void publishesPlainMessageWithThousandsSeparator() {
            create("ETH", "PRICE_BELOW", "3000");

            alertService.evaluate(price("ETH", "2985.10", "3100"));

            assertThat(publishedAlerts().get(0).message()).isEqualTo("ETH fell below $3,000.00. Now $2,985.10.");
        }
    }

    @Nested
    class PercentDropRule {

        @Test
        void firesWhenDropEqualsThreshold() {
            AlertResponse alert = create("BTC", "PERCENT_DROP", "1");

            alertService.evaluate(price("BTC", "99.00", "100.00"));

            assertThat(stateOf(alert)).isEqualTo(AlertState.TRIGGERED);
        }

        @Test
        void doesNotFireJustBelowThreshold() {
            AlertResponse alert = create("BTC", "PERCENT_DROP", "1");

            alertService.evaluate(price("BTC", "99.01", "100.00"));

            assertThat(stateOf(alert)).isEqualTo(AlertState.ACTIVE);
        }

        @Test
        void roundsDropHalfUpToTwoDecimalsBeforeComparing() {
            // 1000 minus 990.05 is 9.95, a 0.995 percent drop, which rounds half up to 1.00.
            AlertResponse alert = create("BTC", "PERCENT_DROP", "1");

            alertService.evaluate(price("BTC", "990.05", "1000"));

            assertThat(stateOf(alert)).isEqualTo(AlertState.TRIGGERED);
        }

        @Test
        void dropThatRoundsDownDoesNotFire() {
            // 1000 minus 990.06 is 9.94, a 0.994 percent drop, which rounds to 0.99.
            AlertResponse alert = create("BTC", "PERCENT_DROP", "1");

            alertService.evaluate(price("BTC", "990.06", "1000"));

            assertThat(stateOf(alert)).isEqualTo(AlertState.ACTIVE);
        }

        @Test
        void priceAtTheHighIsNoDrop() {
            AlertResponse alert = create("BTC", "PERCENT_DROP", "0.01");

            alertService.evaluate(price("BTC", "47000", "47000"));

            assertThat(stateOf(alert)).isEqualTo(AlertState.ACTIVE);
        }

        @Test
        void publishesPlainMessageWithDropAndHigh() {
            create("BTC", "PERCENT_DROP", "0.5");

            alertService.evaluate(price("BTC", "50000.00", "50500.00"));

            assertThat(publishedAlerts().get(0).message())
                    .isEqualTo("BTC dropped 0.99% from its 60 minute high of $50,500.00. Now $50,000.00.");
        }

        @Test
        void sampleScriptStepSevenFiresAOnePercentRule() {
            AlertResponse alert = create("BTC", "PERCENT_DROP", "1");

            alertService.evaluate(price("BTC", "46400.00", "47000"));

            assertThat(stateOf(alert)).isEqualTo(AlertState.TRIGGERED);
            assertThat(publishedAlerts().get(0).message()).startsWith("BTC dropped 1.28%");
        }
    }

    @Nested
    class Evaluating {

        @Test
        void publishedEventCarriesRuleAndPriceDetails() {
            AlertResponse alert = create("SOL", "PRICE_ABOVE", "60");

            alertService.evaluate(price("SOL", "60.15", "60.15"));

            AlertTriggeredEvent event = publishedAlerts().get(0);
            assertThat(event.eventId()).isNotNull();
            assertThat(event.alertId()).isEqualTo(alert.id());
            assertThat(event.symbol()).isEqualTo("SOL");
            assertThat(event.ruleType()).isEqualTo(RuleType.PRICE_ABOVE);
            assertThat(event.threshold()).isEqualByComparingTo("60");
            assertThat(event.price()).isEqualByComparingTo("60.15");
            assertThat(event.priceSource()).isEqualTo(PriceSource.SAMPLE);
            assertThat(event.triggeredAt()).isEqualTo(now);
        }

        @Test
        void publishesToAlertsExchangeWithCoinRoutingKey() {
            create("SOL", "PRICE_ABOVE", "60");

            alertService.evaluate(price("SOL", "61", "61"));

            verify(rabbitTemplate).send(eq("crypto.alerts"), eq("alert.triggered.SOL"), any(Message.class));
        }

        @Test
        void triggeredRuleSetsLastTriggeredAt() {
            AlertResponse alert = create("SOL", "PRICE_ABOVE", "60");

            alertService.evaluate(price("SOL", "61", "61"));

            assertThat(alertService.getAlert(alert.id()).lastTriggeredAt()).isEqualTo(now);
        }

        @Test
        void triggeredRuleDoesNotFireAgain() {
            create("SOL", "PRICE_ABOVE", "60");
            alertService.evaluate(price("SOL", "61", "61"));

            alertService.evaluate(price("SOL", "62", "62"));

            assertThat(publishedAlerts()).hasSize(1);
        }

        @Test
        void onlyRulesForTheEventCoinAreChecked() {
            AlertResponse ethRule = create("ETH", "PRICE_ABOVE", "1");

            alertService.evaluate(price("SOL", "61", "61"));

            assertThat(stateOf(ethRule)).isEqualTo(AlertState.ACTIVE);
            assertThat(publishedAlerts()).isEmpty();
        }

        @Test
        void everyMatchingRulePublishesItsOwnEvent() {
            create("SOL", "PRICE_ABOVE", "60");
            create("SOL", "PRICE_ABOVE", "55");
            create("SOL", "PRICE_BELOW", "50");

            alertService.evaluate(price("SOL", "61", "61"));

            assertThat(publishedAlerts()).hasSize(2);
        }

        @Test
        void rearmedRuleFiresAgain() {
            AlertResponse alert = create("SOL", "PRICE_ABOVE", "60");
            alertService.evaluate(price("SOL", "61", "61"));
            alertService.rearm(alert.id());

            alertService.evaluate(price("SOL", "61", "61"));

            assertThat(publishedAlerts()).hasSize(2);
        }
    }

    @Nested
    class Snoozing {

        @Test
        void activeRuleCanBeSnoozed() {
            AlertResponse alert = create("SOL", "PRICE_ABOVE", "60");

            AlertResponse snoozed = alertService.snooze(alert.id(), 10);

            assertThat(snoozed.state()).isEqualTo(AlertState.SNOOZED);
            assertThat(snoozed.snoozedUntil()).isEqualTo(now.plus(Duration.ofMinutes(10)));
        }

        @Test
        void triggeredRuleCanBeSnoozed() {
            AlertResponse alert = create("SOL", "PRICE_ABOVE", "60");
            alertService.evaluate(price("SOL", "61", "61"));

            assertThat(alertService.snooze(alert.id(), 10).state()).isEqualTo(AlertState.SNOOZED);
        }

        @Test
        void snoozedRuleCanNotBeSnoozedAgain() {
            AlertResponse alert = create("SOL", "PRICE_ABOVE", "60");
            alertService.snooze(alert.id(), 10);

            assertThatThrownBy(() -> alertService.snooze(alert.id(), 10))
                    .isInstanceOf(AlertStateException.class);
        }

        @Test
        void snoozedRuleIsNotCheckedBeforeSnoozeEnds() {
            AlertResponse alert = create("SOL", "PRICE_ABOVE", "60");
            alertService.snooze(alert.id(), 10);
            now = now.plus(Duration.ofMinutes(9));

            alertService.evaluate(price("SOL", "61", "61"));

            assertThat(stateOf(alert)).isEqualTo(AlertState.SNOOZED);
            assertThat(publishedAlerts()).isEmpty();
        }

        @Test
        void expiredSnoozeGoesBackToActiveAndIsCheckedAtOnce() {
            AlertResponse alert = create("SOL", "PRICE_ABOVE", "60");
            alertService.snooze(alert.id(), 10);
            now = now.plus(Duration.ofMinutes(10));

            alertService.evaluate(price("SOL", "61", "61"));

            assertThat(stateOf(alert)).isEqualTo(AlertState.TRIGGERED);
            assertThat(publishedAlerts()).hasSize(1);
        }

        @Test
        void expiredSnoozeWithoutMatchIsActiveWithNoSnoozeTime() {
            AlertResponse alert = create("SOL", "PRICE_ABOVE", "60");
            alertService.snooze(alert.id(), 10);
            now = now.plus(Duration.ofMinutes(11));

            alertService.evaluate(price("SOL", "59", "59"));

            AlertResponse after = alertService.getAlert(alert.id());
            assertThat(after.state()).isEqualTo(AlertState.ACTIVE);
            assertThat(after.snoozedUntil()).isNull();
        }

        @Test
        void snoozeMinutesMustBeFrom1To1440() {
            AlertResponse alert = create("SOL", "PRICE_ABOVE", "60");

            assertThatThrownBy(() -> alertService.snooze(alert.id(), 0)).isInstanceOf(InvalidAlertException.class);
            assertThatThrownBy(() -> alertService.snooze(alert.id(), 1441)).isInstanceOf(InvalidAlertException.class);
            assertThat(alertService.snooze(alert.id(), 1440).state()).isEqualTo(AlertState.SNOOZED);
        }

        @Test
        void oneMinuteIsTheShortestSnooze() {
            AlertResponse alert = create("SOL", "PRICE_ABOVE", "60");

            assertThat(alertService.snooze(alert.id(), 1).state()).isEqualTo(AlertState.SNOOZED);
        }
    }

    @Nested
    class Rearming {

        @Test
        void triggeredRuleGoesBackToActive() {
            AlertResponse alert = create("SOL", "PRICE_ABOVE", "60");
            alertService.evaluate(price("SOL", "61", "61"));

            assertThat(alertService.rearm(alert.id()).state()).isEqualTo(AlertState.ACTIVE);
        }

        @Test
        void snoozedRuleGoesBackToActiveAndLosesSnoozeTime() {
            AlertResponse alert = create("SOL", "PRICE_ABOVE", "60");
            alertService.snooze(alert.id(), 10);

            AlertResponse rearmed = alertService.rearm(alert.id());

            assertThat(rearmed.state()).isEqualTo(AlertState.ACTIVE);
            assertThat(rearmed.snoozedUntil()).isNull();
        }

        @Test
        void activeRuleCanNotBeRearmed() {
            AlertResponse alert = create("SOL", "PRICE_ABOVE", "60");

            assertThatThrownBy(() -> alertService.rearm(alert.id())).isInstanceOf(AlertStateException.class);
        }
    }

    @Nested
    class CreatingAndReading {

        @Test
        void newRuleStartsActive() {
            AlertResponse alert = create("BTC", "PERCENT_DROP", "0.5");

            assertThat(alert.id()).isNotNull();
            assertThat(alert.state()).isEqualTo(AlertState.ACTIVE);
            assertThat(alert.type()).isEqualTo(RuleType.PERCENT_DROP);
            assertThat(alert.threshold()).isEqualByComparingTo("0.5");
            assertThat(alert.createdAt()).isEqualTo(now);
            assertThat(alert.lastTriggeredAt()).isNull();
            assertThat(alert.snoozedUntil()).isNull();
        }

        @Test
        void symbolAndTypeAreCaseInsensitiveAndStoredUpperCase() {
            AlertResponse alert = create("btc", "percent_drop", "1");

            assertThat(alert.symbol()).isEqualTo("BTC");
            assertThat(alert.type()).isEqualTo(RuleType.PERCENT_DROP);
        }

        @Test
        void listReturnsEveryRule() {
            create("BTC", "PERCENT_DROP", "1");
            create("ETH", "PRICE_BELOW", "1400");

            assertThat(alertService.listAlerts()).hasSize(2);
        }

        @Test
        void getReturnsTheSavedRule() {
            AlertResponse alert = create("SOL", "PRICE_ABOVE", "60");

            assertThat(alertService.getAlert(alert.id())).isEqualTo(alert);
        }

        @Test
        void unknownIdIsNotFound() {
            assertThatThrownBy(() -> alertService.getAlert(999_999)).isInstanceOf(AlertNotFoundException.class);
        }

        @Test
        void deletedRuleIsGone() {
            AlertResponse alert = create("SOL", "PRICE_ABOVE", "60");

            alertService.deleteAlert(alert.id());

            assertThatThrownBy(() -> alertService.getAlert(alert.id())).isInstanceOf(AlertNotFoundException.class);
        }

        @Test
        void deletingUnknownIdIsNotFound() {
            assertThatThrownBy(() -> alertService.deleteAlert(999_999)).isInstanceOf(AlertNotFoundException.class);
        }
    }

    @Nested
    class RejectingBadInput {

        @Test
        void unknownSymbol() {
            assertThatThrownBy(() -> create("DOGE", "PRICE_ABOVE", "1")).isInstanceOf(InvalidAlertException.class);
        }

        @Test
        void missingSymbol() {
            assertThatThrownBy(() -> create(null, "PRICE_ABOVE", "1")).isInstanceOf(InvalidAlertException.class);
        }

        @Test
        void unknownType() {
            assertThatThrownBy(() -> create("BTC", "PRICE_SIDEWAYS", "1")).isInstanceOf(InvalidAlertException.class);
        }

        @Test
        void missingType() {
            assertThatThrownBy(() -> create("BTC", null, "1")).isInstanceOf(InvalidAlertException.class);
        }

        @Test
        void missingThreshold() {
            assertThatThrownBy(() -> create("BTC", "PRICE_ABOVE", null)).isInstanceOf(InvalidAlertException.class);
        }

        @Test
        void zeroThresholdForPriceRule() {
            assertThatThrownBy(() -> create("BTC", "PRICE_BELOW", "0")).isInstanceOf(InvalidAlertException.class);
        }

        @Test
        void negativeThresholdForPriceRule() {
            assertThatThrownBy(() -> create("BTC", "PRICE_ABOVE", "-5")).isInstanceOf(InvalidAlertException.class);
        }

        @Test
        void zeroPercentDrop() {
            assertThatThrownBy(() -> create("BTC", "PERCENT_DROP", "0")).isInstanceOf(InvalidAlertException.class);
        }

        @Test
        void percentDropAbove100() {
            assertThatThrownBy(() -> create("BTC", "PERCENT_DROP", "100.01")).isInstanceOf(InvalidAlertException.class);
        }

        @Test
        void percentDropOf100IsAllowed() {
            assertThat(create("BTC", "PERCENT_DROP", "100").state()).isEqualTo(AlertState.ACTIVE);
        }

        @Test
        void priceRuleAbove100IsAllowed() {
            assertThat(create("BTC", "PRICE_ABOVE", "50000").state()).isEqualTo(AlertState.ACTIVE);
        }
    }

    private AlertResponse create(String symbol, String type, String threshold) {
        BigDecimal value = threshold == null ? null : new BigDecimal(threshold);
        return alertService.createAlert(new CreateAlertRequest(symbol, type, value));
    }

    private AlertState stateOf(AlertResponse alert) {
        return alertService.getAlert(alert.id()).state();
    }

    private PriceUpdatedEvent price(String symbol, String price, String windowHigh) {
        return new PriceUpdatedEvent(UUID.randomUUID(), symbol, new BigDecimal(price), "USD",
                new BigDecimal(windowHigh), 60, PriceSource.SAMPLE, now);
    }

    private List<AlertTriggeredEvent> publishedAlerts() {
        ArgumentCaptor<Message> messages = ArgumentCaptor.forClass(Message.class);
        verify(rabbitTemplate, atLeast(0)).send(eq(MessagingNames.ALERTS_EXCHANGE), anyString(), messages.capture());
        return messages.getAllValues().stream()
                .map(message -> jsonMapper.readValue(message.getBody(), AlertTriggeredEvent.class))
                .toList();
    }
}
