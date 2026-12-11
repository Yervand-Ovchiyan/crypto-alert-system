package com.ovchiyan.cryptoalert.common.messaging;

import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import tools.jackson.databind.json.JsonMapper;

/**
 * Sends any event record to RabbitMQ as JSON.
 * We write the JSON bytes ourselves, so no Spring message converter is involved.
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
