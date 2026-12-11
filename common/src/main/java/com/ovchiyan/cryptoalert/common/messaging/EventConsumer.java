package com.ovchiyan.cryptoalert.common.messaging;

import com.rabbitmq.client.Channel;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * Pattern: Template Method (abstract class).
 * Runs every message through the same four steps: receive, validate, handle, acknowledge.
 * Why: both consumers ack and reject the same safe way and only write their own validate and handle.
 *
 * @param <E> the event record this consumer reads
 */
public abstract class EventConsumer<E> {

    private final Logger log = LoggerFactory.getLogger(getClass());

    private final Class<E> eventType;
    private final JsonMapper jsonMapper;

    protected EventConsumer(Class<E> eventType, JsonMapper jsonMapper) {
        this.eventType = eventType;
        this.jsonMapper = jsonMapper;
    }

    /**
     * The template method. It is final, so no consumer can skip a step.
     * Each subclass calls it from its own @RabbitListener method.
     * Reject means requeue false, so RabbitMQ moves the message to the dead letter queue.
     */
    protected final void consume(Message message, Channel channel) throws IOException {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();
        if (process(message)) {
            channel.basicAck(deliveryTag, false);
        } else {
            channel.basicReject(deliveryTag, false);
        }
    }

    /** Checks required fields and value rules. Returns the first problem, or empty when the event is fine. */
    protected abstract Optional<String> validate(E event);

    /** The service specific work. Throwing here rejects the message. */
    protected abstract void handle(E event);

    /** Receive, validate, and handle. Returns true when the message can be acked. */
    private boolean process(Message message) {
        E event;
        try {
            event = jsonMapper.readValue(message.getBody(), eventType);
        } catch (JacksonException e) {
            log.warn("Rejecting message that can not be read as a {}: {}",
                    eventType.getSimpleName(), e.getOriginalMessage());
            return false;
        }
        Optional<String> problem = validate(event);
        if (problem.isPresent()) {
            log.warn("Rejecting {}: {}", event, problem.get());
            return false;
        }
        return handleSafely(event);
    }

    private boolean handleSafely(E event) {
        try {
            handle(event);
            return true;
        } catch (RuntimeException e) {
            log.error("Rejecting {}: handling failed", event, e);
            return false;
        }
    }

    /** One rule for validate: when passed is false, problem says why. */
    protected record Check(boolean passed, String problem) {
    }

    protected static Check check(boolean passed, String problem) {
        return new Check(passed, problem);
    }

    /** The problem of the first check that did not pass, in the order given. */
    protected static Optional<String> firstProblem(Check... checks) {
        return Arrays.stream(checks).filter(check -> !check.passed()).map(Check::problem).findFirst();
    }

    protected static boolean isAboveZero(BigDecimal value) {
        return value != null && value.signum() > 0;
    }
}
