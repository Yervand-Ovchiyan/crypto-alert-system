package com.ovchiyan.cryptoalert.notification;

import static org.assertj.core.api.Assertions.assertThat;

import com.ovchiyan.cryptoalert.common.event.AlertTriggeredEvent;
import com.ovchiyan.cryptoalert.common.event.PriceSource;
import com.ovchiyan.cryptoalert.common.event.RuleType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.web.context.WebApplicationContext;

/** GET /notifications through Spring MVC without a real server. */
@SpringBootTest
@ActiveProfiles("test")
class NotificationControllerTest {

    @MockitoBean
    RabbitTemplate rabbitTemplate;

    @Autowired
    NotificationService notificationService;

    @Autowired
    NotificationRepository repository;

    @Autowired
    WebApplicationContext context;

    private MockMvcTester mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcTester.from(context);
        repository.deleteAll();
    }

    @Test
    void listReturnsNewestFirstWithTheSourceLabel() {
        record(1L, "2026-12-10T12:00:00Z");
        record(2L, "2026-12-10T12:01:00Z");

        assertThat(mvc.get().uri("/notifications"))
                .hasStatus(HttpStatus.OK)
                .bodyJson()
                .extractingPath("$[*].alertId").asArray().containsExactly(2, 1);
        assertThat(mvc.get().uri("/notifications"))
                .bodyJson()
                .extractingPath("$[0].priceSource").isEqualTo("SAMPLE");
    }

    @Test
    void limitParameterCapsTheList() {
        record(1L, "2026-12-10T12:00:00Z");
        record(2L, "2026-12-10T12:01:00Z");

        assertThat(mvc.get().uri("/notifications?limit=1"))
                .bodyJson()
                .extractingPath("$.length()").isEqualTo(1);
    }

    private void record(Long alertId, String triggeredAt) {
        notificationService.record(new AlertTriggeredEvent(UUID.randomUUID(), alertId, "SOL", RuleType.PRICE_ABOVE,
                new BigDecimal("60"), new BigDecimal("60.15"), "SOL rose above $60.00. Now $60.15.",
                PriceSource.SAMPLE, Instant.parse(triggeredAt)));
    }
}
