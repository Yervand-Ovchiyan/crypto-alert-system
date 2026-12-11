package com.ovchiyan.cryptoalert.notification;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ovchiyan.cryptoalert.common.event.AlertTriggeredEvent;
import com.ovchiyan.cryptoalert.common.event.PriceSource;
import com.ovchiyan.cryptoalert.common.event.RuleType;
import com.rabbitmq.client.Channel;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tools.jackson.databind.json.JsonMapper;

/**
 * Calls the alert event listener directly with a built message and a mocked channel,
 * then checks it acked or rejected without requeue. NotificationService is a mock here.
 */
@SpringBootTest
@ActiveProfiles("test")
class AlertTriggeredListenerTest {

    private static final long DELIVERY_TAG = 9L;

    @MockitoBean
    RabbitTemplate rabbitTemplate;

    @MockitoBean
    NotificationService notificationService;

    @Autowired
    AlertTriggeredListener listener;

    @Autowired
    JsonMapper jsonMapper;

    private final Channel channel = mock(Channel.class);

    @Test
    void validEventIsRecordedThenAcked() throws Exception {
        AlertTriggeredEvent event = event("BTC", "46400.00");
        when(notificationService.record(event)).thenReturn(true);

        listener.onMessage(message(jsonMapper.writeValueAsBytes(event)), channel);

        verify(notificationService).record(event);
        verify(channel).basicAck(DELIVERY_TAG, false);
        verify(channel, never()).basicReject(anyLong(), anyBoolean());
    }

    @Test
    void duplicateEventIsStillAcked() throws Exception {
        AlertTriggeredEvent event = event("BTC", "46400.00");
        when(notificationService.record(event)).thenReturn(false);

        listener.onMessage(message(jsonMapper.writeValueAsBytes(event)), channel);

        verify(channel).basicAck(DELIVERY_TAG, false);
        verify(channel, never()).basicReject(anyLong(), anyBoolean());
    }

    @Test
    void brokenJsonIsRejectedWithoutRequeue() throws Exception {
        listener.onMessage(message("not json at all".getBytes(StandardCharsets.UTF_8)), channel);

        verify(channel).basicReject(DELIVERY_TAG, false);
        verify(notificationService, never()).record(any());
    }

    @Test
    void jsonThatIsNotAnAlertEventIsRejected() throws Exception {
        listener.onMessage(message("{\"broken\": true}".getBytes(StandardCharsets.UTF_8)), channel);

        verify(channel).basicReject(DELIVERY_TAG, false);
        verify(notificationService, never()).record(any());
    }

    @Test
    void eventWithUnknownSymbolIsRejected() throws Exception {
        rejects(event("DOGE", "1"));
    }

    @Test
    void eventWithZeroPriceIsRejected() throws Exception {
        rejects(event("BTC", "0"));
    }

    @Test
    void eventWithBlankMessageIsRejected() throws Exception {
        rejects(new AlertTriggeredEvent(UUID.randomUUID(), 1L, "BTC", RuleType.PRICE_ABOVE, new BigDecimal("1"),
                new BigDecimal("2"), " ", PriceSource.LIVE, Instant.parse("2026-12-10T12:00:00Z")));
    }

    @Test
    void handlerFailureIsRejectedWithoutRequeue() throws Exception {
        AlertTriggeredEvent event = event("BTC", "46400.00");
        when(notificationService.record(event)).thenThrow(new IllegalStateException("database down"));

        listener.onMessage(message(jsonMapper.writeValueAsBytes(event)), channel);

        verify(channel).basicReject(DELIVERY_TAG, false);
        verify(channel, never()).basicAck(anyLong(), anyBoolean());
    }

    private void rejects(AlertTriggeredEvent event) throws Exception {
        listener.onMessage(message(jsonMapper.writeValueAsBytes(event)), channel);

        verify(channel).basicReject(DELIVERY_TAG, false);
        verify(channel, never()).basicAck(anyLong(), anyBoolean());
        verify(notificationService, never()).record(any());
    }

    private AlertTriggeredEvent event(String symbol, String price) {
        return new AlertTriggeredEvent(UUID.randomUUID(), 12L, symbol, RuleType.PERCENT_DROP,
                new BigDecimal("1"), new BigDecimal(price), "BTC dropped 1.28%. Now $46,400.00.",
                PriceSource.SAMPLE, Instant.parse("2026-12-10T12:00:00Z"));
    }

    private Message message(byte[] body) {
        MessageProperties properties = new MessageProperties();
        properties.setDeliveryTag(DELIVERY_TAG);
        properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        return new Message(body, properties);
    }
}
