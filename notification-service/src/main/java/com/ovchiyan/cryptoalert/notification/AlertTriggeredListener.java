package com.ovchiyan.cryptoalert.notification;

import com.ovchiyan.cryptoalert.common.MessagingNames;
import com.ovchiyan.cryptoalert.common.event.AlertTriggeredEvent;
import com.rabbitmq.client.Channel;
import java.io.IOException;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * Reads alert triggered events from notification-service.alert-triggered in four steps:
 * receive, validate, handle, acknowledge. A bad message is rejected without requeue,
 * so RabbitMQ moves it to the dead letter queue.
 */
@Component
public class AlertTriggeredListener {

    private static final Logger log = LoggerFactory.getLogger(AlertTriggeredListener.class);

    private final NotificationService notificationService;
    private final JsonMapper jsonMapper;
    private final List<String> knownSymbols;

    public AlertTriggeredListener(NotificationService notificationService,
                                  JsonMapper jsonMapper,
                                  @Value("${notification.symbols}") List<String> knownSymbols) {
        this.notificationService = notificationService;
        this.jsonMapper = jsonMapper;
        this.knownSymbols = knownSymbols;
    }

    @RabbitListener(queues = MessagingNames.ALERT_TRIGGERED_QUEUE)
    public void onMessage(Message message, Channel channel) throws IOException {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();

        // 1. Receive: turn the bytes into the event record.
        AlertTriggeredEvent event;
        try {
            event = jsonMapper.readValue(message.getBody(), AlertTriggeredEvent.class);
        } catch (JacksonException e) {
            log.warn("Rejecting alert message that can not be read as an AlertTriggeredEvent: {}",
                    e.getOriginalMessage());
            channel.basicReject(deliveryTag, false);
            return;
        }

        // 2. Validate: required fields and value rules.
        String problem = null;
        if (event.eventId() == null) {
            problem = "eventId is missing";
        } else if (event.alertId() == null) {
            problem = "alertId is missing";
        } else if (event.symbol() == null || !knownSymbols.contains(event.symbol())) {
            problem = "unknown symbol " + event.symbol();
        } else if (event.ruleType() == null) {
            problem = "ruleType is missing";
        } else if (event.threshold() == null || event.threshold().signum() <= 0) {
            problem = "threshold must be above 0";
        } else if (event.price() == null || event.price().signum() <= 0) {
            problem = "price must be above 0";
        } else if (event.message() == null || event.message().isBlank()) {
            problem = "message is missing";
        } else if (event.priceSource() == null) {
            problem = "priceSource is missing";
        } else if (event.triggeredAt() == null) {
            problem = "triggeredAt is missing";
        }
        if (problem != null) {
            log.warn("Rejecting alert event {}: {}", event.eventId(), problem);
            channel.basicReject(deliveryTag, false);
            return;
        }

        // 3. Handle: save it once. A duplicate eventId is skipped inside record and still acked.
        try {
            notificationService.record(event);
        } catch (RuntimeException e) {
            log.error("Rejecting alert event {}: handling failed", event.eventId(), e);
            channel.basicReject(deliveryTag, false);
            return;
        }

        // 4. Acknowledge: RabbitMQ can delete the message now.
        channel.basicAck(deliveryTag, false);
    }
}
