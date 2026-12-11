package com.ovchiyan.cryptoalert.common.messaging;

import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import tools.jackson.databind.json.JsonMapper;

/**
 * Pattern: Observer (subject).
 * Publishes any event record to a RabbitMQ exchange as JSON, without knowing who listens.
 * Why: a new subscriber is one new queue and binding, with no change to the publisher.
 */
public class EventPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final JsonMapper jsonMapper;

    public EventPublisher(RabbitTemplate rabbitTemplate, JsonMapper jsonMapper) {
        this.rabbitTemplate = rabbitTemplate;
        this.jsonMapper = jsonMapper;
    }

    public void publish(String exchange, String routingKey, Object event) {
        byte[] body = jsonMapper.writeValueAsBytes(event);

        MessageProperties properties = new MessageProperties();
        properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        // Persistent messages are written to disk by RabbitMQ, so they survive a broker restart.
        properties.setDeliveryMode(MessageDeliveryMode.PERSISTENT);

        rabbitTemplate.send(exchange, routingKey, new Message(body, properties));
    }
}
