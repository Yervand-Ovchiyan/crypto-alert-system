package com.ovchiyan.cryptoalert.alert;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.ovchiyan.cryptoalert.common.event.PriceSource;
import com.ovchiyan.cryptoalert.common.event.PriceUpdatedEvent;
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
 * Calls the price event listener directly with a built message and a mocked channel,
 * then checks it acked or rejected without requeue. AlertService is a mock here.
 */
@SpringBootTest
@ActiveProfiles("test")
class PriceUpdateListenerTest {

    private static final long DELIVERY_TAG = 7L;

    @MockitoBean
    RabbitTemplate rabbitTemplate;

    @MockitoBean
    AlertService alertService;

    @Autowired
    PriceUpdateListener listener;

    @Autowired
    JsonMapper jsonMapper;

    private final Channel channel = mock(Channel.class);

    @Test
    void validEventIsHandledThenAcked() throws Exception {
        PriceUpdatedEvent event = event("BTC", "46400.00", "47000");

        listener.onMessage(message(jsonMapper.writeValueAsBytes(event)), channel);

        verify(alertService).evaluate(event);
        verify(channel).basicAck(DELIVERY_TAG, false);
        verify(channel, never()).basicReject(anyLong(), anyBoolean());
    }

    @Test
    void brokenJsonIsRejectedWithoutRequeue() throws Exception {
        listener.onMessage(message("not json at all".getBytes(StandardCharsets.UTF_8)), channel);

        verify(channel).basicReject(DELIVERY_TAG, false);
        verify(channel, never()).basicAck(anyLong(), anyBoolean());
        verify(alertService, never()).evaluate(any());
    }

    @Test
    void jsonThatIsNotAPriceEventIsRejected() throws Exception {
        listener.onMessage(message("{\"broken\": true}".getBytes(StandardCharsets.UTF_8)), channel);

        verify(channel).basicReject(DELIVERY_TAG, false);
        verify(alertService, never()).evaluate(any());
    }

    @Test
    void eventWithUnknownSymbolIsRejected() throws Exception {
        rejects(event("DOGE", "1", "1"));
    }

    @Test
    void eventWithZeroPriceIsRejected() throws Exception {
        rejects(event("BTC", "0", "47000"));
    }

    @Test
    void eventWithZeroWindowHighIsRejected() throws Exception {
        rejects(event("BTC", "46000", "0"));
    }

    @Test
    void eventWithoutEventIdIsRejected() throws Exception {
        rejects(new PriceUpdatedEvent(null, "BTC", new BigDecimal("1"), "USD", new BigDecimal("1"), 60,
                PriceSource.LIVE, Instant.parse("2026-12-10T12:00:00Z")));
    }

    @Test
    void eventWithoutSourceIsRejected() throws Exception {
        rejects(new PriceUpdatedEvent(UUID.randomUUID(), "BTC", new BigDecimal("1"), "USD", new BigDecimal("1"),
                60, null, Instant.parse("2026-12-10T12:00:00Z")));
    }

    @Test
    void handlerFailureIsRejectedWithoutRequeue() throws Exception {
        PriceUpdatedEvent event = event("BTC", "46400.00", "47000");
        doThrow(new IllegalStateException("database down")).when(alertService).evaluate(event);

        listener.onMessage(message(jsonMapper.writeValueAsBytes(event)), channel);

        verify(channel).basicReject(DELIVERY_TAG, false);
        verify(channel, never()).basicAck(anyLong(), anyBoolean());
    }

    private void rejects(PriceUpdatedEvent event) throws Exception {
        listener.onMessage(message(jsonMapper.writeValueAsBytes(event)), channel);

        verify(channel).basicReject(DELIVERY_TAG, false);
        verify(channel, never()).basicAck(anyLong(), anyBoolean());
        verify(alertService, never()).evaluate(any());
    }

    private PriceUpdatedEvent event(String symbol, String price, String windowHigh) {
        return new PriceUpdatedEvent(UUID.randomUUID(), symbol, new BigDecimal(price), "USD",
                new BigDecimal(windowHigh), 60, PriceSource.SAMPLE, Instant.parse("2026-12-10T12:00:00Z"));
    }

    private Message message(byte[] body) {
        MessageProperties properties = new MessageProperties();
        properties.setDeliveryTag(DELIVERY_TAG);
        properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        return new Message(body, properties);
    }
}
