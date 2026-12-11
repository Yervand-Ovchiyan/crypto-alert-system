package com.ovchiyan.cryptoalert.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.ovchiyan.cryptoalert.common.event.AlertTriggeredEvent;
import com.ovchiyan.cryptoalert.common.event.PriceSource;
import com.ovchiyan.cryptoalert.common.event.RuleType;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** NotificationService through its public methods only, taken from the Spring test context. */
@SpringBootTest
@ActiveProfiles("test")
class NotificationServiceTest {

    @MockitoBean
    RabbitTemplate rabbitTemplate;

    @MockitoBean
    Clock clock;

    @Autowired
    NotificationService notificationService;

    // Only used to start each test with an empty table. NotificationService has no delete method.
    @Autowired
    NotificationRepository repository;

    private final Instant now = Instant.parse("2026-12-10T12:00:05Z");
    private final Instant firstTrigger = Instant.parse("2026-12-10T12:00:00Z");

    @BeforeEach
    void setUp() {
        when(clock.instant()).thenReturn(now);
        repository.deleteAll();
    }

    @Test
    void recordSavesEveryFieldOfTheEvent() {
        AlertTriggeredEvent event = event(12L, firstTrigger);

        boolean saved = notificationService.record(event);

        assertThat(saved).isTrue();
        NotificationResponse notification = notificationService.recent(50).get(0);
        assertThat(notification.eventId()).isEqualTo(event.eventId());
        assertThat(notification.alertId()).isEqualTo(12L);
        assertThat(notification.symbol()).isEqualTo("BTC");
        assertThat(notification.ruleType()).isEqualTo(RuleType.PERCENT_DROP);
        assertThat(notification.threshold()).isEqualByComparingTo("1");
        assertThat(notification.price()).isEqualByComparingTo("46400.00");
        assertThat(notification.message()).isEqualTo(event.message());
        assertThat(notification.priceSource()).isEqualTo(PriceSource.SAMPLE);
        assertThat(notification.triggeredAt()).isEqualTo(firstTrigger);
        assertThat(notification.receivedAt()).isEqualTo(now);
    }

    @Test
    void sameEventIdIsSavedOnlyOnce() {
        AlertTriggeredEvent event = event(12L, firstTrigger);

        boolean first = notificationService.record(event);
        boolean second = notificationService.record(event);

        assertThat(first).isTrue();
        assertThat(second).isFalse();
        assertThat(notificationService.recent(50)).hasSize(1);
    }

    @Test
    void differentEventsForTheSameAlertAreBothSaved() {
        notificationService.record(event(12L, firstTrigger));
        notificationService.record(event(12L, firstTrigger.plusSeconds(60)));

        assertThat(notificationService.recent(50)).hasSize(2);
    }

    @Test
    void recentIsNewestFirst() {
        notificationService.record(event(1L, firstTrigger));
        notificationService.record(event(3L, firstTrigger.plus(Duration.ofMinutes(2))));
        notificationService.record(event(2L, firstTrigger.plus(Duration.ofMinutes(1))));

        assertThat(notificationService.recent(50)).extracting(NotificationResponse::alertId).containsExactly(3L, 2L, 1L);
    }

    @Test
    void recentReturnsAtMostLimit() {
        recordMany(5);

        assertThat(notificationService.recent(2)).hasSize(2);
    }

    @Test
    void limitBelowOneUsesTheDefaultOf50() {
        recordMany(55);

        assertThat(notificationService.recent(0)).hasSize(50);
    }

    @Test
    void limitAbove200IsCutTo200() {
        recordMany(201);

        assertThat(notificationService.recent(500)).hasSize(200);
    }

    @Test
    void recentIsEmptyWhenNothingWasSaved() {
        assertThat(notificationService.recent(50)).isEmpty();
    }

    private void recordMany(int count) {
        for (int i = 0; i < count; i++) {
            notificationService.record(event((long) i, firstTrigger.plusSeconds(i)));
        }
    }

    private AlertTriggeredEvent event(Long alertId, Instant triggeredAt) {
        return new AlertTriggeredEvent(UUID.randomUUID(), alertId, "BTC", RuleType.PERCENT_DROP,
                new BigDecimal("1"), new BigDecimal("46400.00"),
                "BTC dropped 1.28% from its 60 minute high of $47,000.00. Now $46,400.00.",
                PriceSource.SAMPLE, triggeredAt);
    }
}
