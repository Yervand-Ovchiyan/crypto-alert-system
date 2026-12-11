package com.ovchiyan.cryptoalert.alert;

import com.ovchiyan.cryptoalert.common.MessagingNames;
import com.ovchiyan.cryptoalert.common.event.PriceUpdatedEvent;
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
 * Reads price updated events from alert-service.price-updates and passes good ones to AlertService.
 * Why: only the checks and handling for this event live here, and the price service never knows it exists.
 */
@Component
public class PriceUpdateListener extends EventConsumer<PriceUpdatedEvent> {

    private final AlertService alertService;
    private final List<String> knownSymbols;

    public PriceUpdateListener(AlertService alertService,
                               JsonMapper jsonMapper,
                               @Value("${alert.symbols}") List<String> knownSymbols) {
        super(PriceUpdatedEvent.class, jsonMapper);
        this.alertService = alertService;
        this.knownSymbols = knownSymbols;
    }

    /** RabbitMQ calls this for every message. The base class runs the four steps. */
    @RabbitListener(queues = MessagingNames.PRICE_UPDATES_QUEUE)
    public void onMessage(Message message, Channel channel) throws IOException {
        consume(message, channel);
    }

    @Override
    protected Optional<String> validate(PriceUpdatedEvent event) {
        return firstProblem(
                check(event.eventId() != null, "eventId is missing"),
                check(knownSymbols.contains(event.symbol()), "unknown symbol " + event.symbol()),
                check(isAboveZero(event.price()), "price must be above 0"),
                check(isAboveZero(event.windowHigh()), "windowHigh must be above 0"),
                check(event.windowMinutes() > 0, "windowMinutes must be above 0"),
                check(event.source() != null, "source is missing"),
                check(event.observedAt() != null, "observedAt is missing"));
    }

    @Override
    protected void handle(PriceUpdatedEvent event) {
        alertService.evaluate(event);
    }
}
