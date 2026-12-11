package com.ovchiyan.cryptoalert.notification.config;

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
 * The notification service only consumes alert events. It declares the alert exchange, its
 * queue with dead letter settings, the dead letter exchange, its dead letter queue, and both
 * bindings. Spring's RabbitAdmin creates these in RabbitMQ when the first connection opens.
 */
@Configuration
public class RabbitTopologyConfig {

    @Bean
    public Declarables alertTriggeredTopology() {
        TopicExchange alertsExchange = ExchangeBuilder.topicExchange(MessagingNames.ALERTS_EXCHANGE)
                .durable(true)
                .build();
        DirectExchange deadLetterExchange = ExchangeBuilder.directExchange(MessagingNames.DEAD_LETTER_EXCHANGE)
                .durable(true)
                .build();

        // A rejected message goes to crypto.dlx with the dead letter queue name as its routing key.
        Queue alertTriggeredQueue = QueueBuilder.durable(MessagingNames.ALERT_TRIGGERED_QUEUE)
                .withArgument(MessagingNames.DEAD_LETTER_EXCHANGE_ARGUMENT, MessagingNames.DEAD_LETTER_EXCHANGE)
                .withArgument(MessagingNames.DEAD_LETTER_ROUTING_KEY_ARGUMENT, MessagingNames.ALERT_TRIGGERED_DLQ)
                .build();
        Queue alertTriggeredDeadLetterQueue = QueueBuilder.durable(MessagingNames.ALERT_TRIGGERED_DLQ).build();

        // Observer: this binding is the notification service subscribing to alert events.
        // The alert service publishes to crypto.alerts and never knows this subscriber exists.
        Binding alertTriggeredBinding = BindingBuilder.bind(alertTriggeredQueue)
                .to(alertsExchange)
                .with(MessagingNames.ALERT_TRIGGERED_BINDING_KEY);
        Binding deadLetterBinding = BindingBuilder.bind(alertTriggeredDeadLetterQueue)
                .to(deadLetterExchange)
                .with(MessagingNames.ALERT_TRIGGERED_DLQ);

        return new Declarables(alertsExchange, deadLetterExchange,
                alertTriggeredQueue, alertTriggeredDeadLetterQueue,
                alertTriggeredBinding, deadLetterBinding);
    }
}
