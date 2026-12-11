package com.ovchiyan.cryptoalert.common.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.ovchiyan.cryptoalert.common.MessagingNames;
import com.ovchiyan.cryptoalert.common.event.PriceSource;
import com.ovchiyan.cryptoalert.common.event.PriceUpdatedEvent;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class EventPublisherTest {

    private final RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private final EventPublisher publisher = new EventPublisher(rabbitTemplate, jsonMapper);

    private final PriceUpdatedEvent event = new PriceUpdatedEvent(
            UUID.fromString("6f1c2a90-0000-4000-8000-000000000001"),
            "BTC",
            new BigDecimal("50085.625"),
            "USD",
            new BigDecimal("50500.00"),
            60,
            PriceSource.LIVE,
            Instant.parse("2026-12-09T16:41:00Z"));

    @Test
    void publishSendsToTheGivenExchangeAndRoutingKey() {
        publisher.publish(MessagingNames.PRICES_EXCHANGE, "price.BTC", event);

        verify(rabbitTemplate).send(eq("crypto.prices"), eq("price.BTC"), any(Message.class));
    }

    @Test
    void publishedMessageIsPersistentJson() {
        Message message = publishAndCapture();

        assertThat(message.getMessageProperties().getContentType()).isEqualTo("application/json");
        assertThat(message.getMessageProperties().getDeliveryMode()).isEqualTo(MessageDeliveryMode.PERSISTENT);
    }

    @Test
    void bodyHasExactPriceAndIsoTime() {
        JsonNode body = jsonMapper.readTree(publishAndCapture().getBody());

        assertThat(body.get("eventId").asString()).isEqualTo("6f1c2a90-0000-4000-8000-000000000001");
        assertThat(body.get("price").decimalValue()).isEqualByComparingTo("50085.625");
        assertThat(body.get("windowHigh").decimalValue()).isEqualByComparingTo("50500.00");
        assertThat(body.get("source").asString()).isEqualTo("LIVE");
        assertThat(body.get("observedAt").asString()).isEqualTo("2026-12-09T16:41:00Z");
    }

    @Test
    void bodyReadsBackIntoTheSameRecord() {
        PriceUpdatedEvent readBack = jsonMapper.readValue(publishAndCapture().getBody(), PriceUpdatedEvent.class);

        assertThat(readBack).isEqualTo(event);
    }

    private Message publishAndCapture() {
        publisher.publish(MessagingNames.PRICES_EXCHANGE, "price.BTC", event);
        ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
        verify(rabbitTemplate).send(any(String.class), any(String.class), captor.capture());
        return captor.getValue();
    }
}
