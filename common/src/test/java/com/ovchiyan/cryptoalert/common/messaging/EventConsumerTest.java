package com.ovchiyan.cryptoalert.common.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.rabbitmq.client.Channel;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import tools.jackson.databind.json.JsonMapper;

/** The four fixed steps of the base consumer, checked through a small test subclass. */
class EventConsumerTest {

    private static final long DELIVERY_TAG = 42L;

    record TestEvent(UUID eventId, String name, BigDecimal amount) {
    }

    /** Accepts events with an id and an amount above 0. The name "fail" makes handle throw. */
    static class TestConsumer extends EventConsumer<TestEvent> {
        final List<TestEvent> handled = new ArrayList<>();

        TestConsumer(JsonMapper jsonMapper) {
            super(TestEvent.class, jsonMapper);
        }

        @Override
        protected Optional<String> validate(TestEvent event) {
            return firstProblem(
                    check(event.eventId() != null, "eventId is missing"),
                    check(isAboveZero(event.amount()), "amount must be above 0"));
        }

        @Override
        protected void handle(TestEvent event) {
            if ("fail".equals(event.name())) {
                throw new IllegalStateException("database down");
            }
            handled.add(event);
        }
    }

    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private final TestConsumer consumer = new TestConsumer(jsonMapper);
    private final Channel channel = mock(Channel.class);

    @Test
    void goodMessageIsHandledThenAcked() throws Exception {
        TestEvent event = new TestEvent(UUID.randomUUID(), "ok", new BigDecimal("1.5"));

        consumer.consume(message(jsonMapper.writeValueAsString(event)), channel);

        assertThat(consumer.handled).containsExactly(event);
        verify(channel).basicAck(DELIVERY_TAG, false);
        verify(channel, never()).basicReject(anyLong(), anyBoolean());
    }

    @Test
    void brokenJsonIsRejectedWithoutRequeueAndNotHandled() throws Exception {
        consumer.consume(message("not json at all"), channel);

        assertThat(consumer.handled).isEmpty();
        verify(channel).basicReject(DELIVERY_TAG, false);
        verify(channel, never()).basicAck(anyLong(), anyBoolean());
    }

    @Test
    void invalidEventIsRejectedWithoutRequeueAndNotHandled() throws Exception {
        TestEvent event = new TestEvent(UUID.randomUUID(), "ok", BigDecimal.ZERO);

        consumer.consume(message(jsonMapper.writeValueAsString(event)), channel);

        assertThat(consumer.handled).isEmpty();
        verify(channel).basicReject(DELIVERY_TAG, false);
        verify(channel, never()).basicAck(anyLong(), anyBoolean());
    }

    @Test
    void handlerFailureIsRejectedWithoutRequeue() throws Exception {
        TestEvent event = new TestEvent(UUID.randomUUID(), "fail", BigDecimal.ONE);

        consumer.consume(message(jsonMapper.writeValueAsString(event)), channel);

        verify(channel).basicReject(DELIVERY_TAG, false);
        verify(channel, never()).basicAck(anyLong(), anyBoolean());
    }

    @Test
    void validateReportsTheFirstFailedCheck() {
        Optional<String> problem = consumer.validate(new TestEvent(null, "ok", BigDecimal.ZERO));

        assertThat(problem).contains("eventId is missing");
    }

    @Test
    void validateIsEmptyWhenEveryCheckPasses() {
        assertThat(consumer.validate(new TestEvent(UUID.randomUUID(), "ok", BigDecimal.TEN))).isEmpty();
    }

    private Message message(String body) {
        MessageProperties properties = new MessageProperties();
        properties.setDeliveryTag(DELIVERY_TAG);
        properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        return new Message(body.getBytes(StandardCharsets.UTF_8), properties);
    }
}
