package com.ovchiyan.cryptoalert.alert.config;

import com.ovchiyan.cryptoalert.common.MessagingNames;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.ExchangeBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The alert service consumes price events and publishes alert events.
 * As a consumer it declares the price exchange, its queue with dead letter settings, the dead
 * letter exchange, its dead letter queue, and both bindings. As a publisher it declares the
 * alert exchange. Spring's RabbitAdmin creates these in RabbitMQ when the first connection opens.
 */
@Configuration
public class RabbitTopologyConfig {

    @Bean
    public Declarables priceUpdatesTopology() {
        TopicExchange pricesExchange = ExchangeBuilder.topicExchange(MessagingNames.PRICES_EXCHANGE)
                .durable(true)
                .build();
        DirectExchange deadLetterExchange = ExchangeBuilder.directExchange(MessagingNames.DEAD_LETTER_EXCHANGE)
                .durable(true)
                .build();

        // A rejected message goes to crypto.dlx with the dead letter queue name as its routing key.
        Queue priceUpdatesQueue = QueueBuilder.durable(MessagingNames.PRICE_UPDATES_QUEUE)
                .withArgument(MessagingNames.DEAD_LETTER_EXCHANGE_ARGUMENT, MessagingNames.DEAD_LETTER_EXCHANGE)
                .withArgument(MessagingNames.DEAD_LETTER_ROUTING_KEY_ARGUMENT, MessagingNames.PRICE_UPDATES_DLQ)
                .build();
        Queue priceUpdatesDeadLetterQueue = QueueBuilder.durable(MessagingNames.PRICE_UPDATES_DLQ).build();

        // Observer: this binding is the alert service subscribing to price events.
        // The price service publishes to crypto.prices and never knows this subscriber exists.
        Binding priceUpdatesBinding = BindingBuilder.bind(priceUpdatesQueue)
                .to(pricesExchange)
                .with(MessagingNames.PRICE_UPDATES_BINDING_KEY);
        Binding deadLetterBinding = BindingBuilder.bind(priceUpdatesDeadLetterQueue)
                .to(deadLetterExchange)
                .with(MessagingNames.PRICE_UPDATES_DLQ);

        return new Declarables(pricesExchange, deadLetterExchange,
                priceUpdatesQueue, priceUpdatesDeadLetterQueue,
                priceUpdatesBinding, deadLetterBinding);
    }

    @Bean
    public Declarables alertsTopology() {
        TopicExchange alertsExchange = ExchangeBuilder.topicExchange(MessagingNames.ALERTS_EXCHANGE)
                .durable(true)
                .build();
        return new Declarables(alertsExchange);
    }
}
