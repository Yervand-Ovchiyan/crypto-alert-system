package com.ovchiyan.cryptoalert.notification;

import com.ovchiyan.cryptoalert.common.MessagingNames;
import com.ovchiyan.cryptoalert.common.event.AlertTriggeredEvent;
import com.ovchiyan.cryptoalert.common.messaging.EventConsumer;
import com.rabbitmq.client.Channel;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * Pattern: Template Method (concrete class) and Observer (observer).
 * Reads alert triggered events from notification-service.alert-triggered and saves good ones once.
 * Why: only the checks and handling for this event live here, and the alert service never knows it exists.
 */
@Component
public class AlertTriggeredListener extends EventConsumer<AlertTriggeredEvent> {

    private final NotificationService notificationService;
    private final List<String> knownSymbols;

    public AlertTriggeredListener(NotificationService notificationService,
                                  JsonMapper jsonMapper,
                                  @Value("${notification.symbols}") List<String> knownSymbols) {
        super(AlertTriggeredEvent.class, jsonMapper);
        this.notificationService = notificationService;
        this.knownSymbols = knownSymbols;
    }

    /** RabbitMQ calls this for every message. The base class runs the four steps. */
    @RabbitListener(queues = MessagingNames.ALERT_TRIGGERED_QUEUE)
    public void onMessage(Message message, Channel channel) throws IOException {
        consume(message, channel);
    }

    @Override
    protected Optional<String> validate(AlertTriggeredEvent event) {
        return firstProblem(
                check(event.eventId() != null, "eventId is missing"),
                check(event.alertId() != null, "alertId is missing"),
                check(knownSymbols.contains(event.symbol()), "unknown symbol " + event.symbol()),
                check(event.ruleType() != null, "ruleType is missing"),
                check(isAboveZero(event.threshold()), "threshold must be above 0"),
                check(isAboveZero(event.price()), "price must be above 0"),
                check(event.message() != null && !event.message().isBlank(), "message is missing"),
                check(event.priceSource() != null, "priceSource is missing"),
                check(event.triggeredAt() != null, "triggeredAt is missing"));
    }

    /** A duplicate eventId is skipped inside record and still acked. */
    @Override
    protected void handle(AlertTriggeredEvent event) {
        notificationService.record(event);
    }
}
