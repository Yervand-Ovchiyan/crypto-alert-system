package com.ovchiyan.cryptoalert.alert;

import com.ovchiyan.cryptoalert.common.MessagingNames;
import com.ovchiyan.cryptoalert.common.event.PriceUpdatedEvent;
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
 * Reads price updated events from alert-service.price-updates in four steps:
 * receive, validate, handle, acknowledge. A bad message is rejected without requeue,
 * so RabbitMQ moves it to the dead letter queue.
 */
@Component
public class PriceUpdateListener {

    private static final Logger log = LoggerFactory.getLogger(PriceUpdateListener.class);

    private final AlertService alertService;
    private final JsonMapper jsonMapper;
    private final List<String> knownSymbols;

    public PriceUpdateListener(AlertService alertService,
                               JsonMapper jsonMapper,
                               @Value("${alert.symbols}") List<String> knownSymbols) {
        this.alertService = alertService;
        this.jsonMapper = jsonMapper;
        this.knownSymbols = knownSymbols;
    }

    @RabbitListener(queues = MessagingNames.PRICE_UPDATES_QUEUE)
    public void onMessage(Message message, Channel channel) throws IOException {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();

        // 1. Receive: turn the bytes into the event record.
        PriceUpdatedEvent event;
        try {
            event = jsonMapper.readValue(message.getBody(), PriceUpdatedEvent.class);
        } catch (JacksonException e) {
            log.warn("Rejecting price message that can not be read as a PriceUpdatedEvent: {}",
                    e.getOriginalMessage());
            channel.basicReject(deliveryTag, false);
            return;
        }

        // 2. Validate: required fields and value rules.
        String problem = null;
        if (event.eventId() == null) {
            problem = "eventId is missing";
        } else if (event.symbol() == null || !knownSymbols.contains(event.symbol())) {
            problem = "unknown symbol " + event.symbol();
        } else if (event.price() == null || event.price().signum() <= 0) {
            problem = "price must be above 0";
        } else if (event.windowHigh() == null || event.windowHigh().signum() <= 0) {
            problem = "windowHigh must be above 0";
        } else if (event.windowMinutes() <= 0) {
            problem = "windowMinutes must be above 0";
        } else if (event.source() == null) {
            problem = "source is missing";
        } else if (event.observedAt() == null) {
            problem = "observedAt is missing";
        }
        if (problem != null) {
            log.warn("Rejecting price event {}: {}", event.eventId(), problem);
            channel.basicReject(deliveryTag, false);
            return;
        }

        // 3. Handle: check the rules for this coin.
        try {
            alertService.evaluate(event);
        } catch (RuntimeException e) {
            log.error("Rejecting price event {}: handling failed", event.eventId(), e);
            channel.basicReject(deliveryTag, false);
            return;
        }

        // 4. Acknowledge: RabbitMQ can delete the message now.
        channel.basicAck(deliveryTag, false);
    }
}
