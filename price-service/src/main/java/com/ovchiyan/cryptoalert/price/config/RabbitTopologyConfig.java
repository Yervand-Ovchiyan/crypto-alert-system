package com.ovchiyan.cryptoalert.price.config;

import com.ovchiyan.cryptoalert.common.MessagingNames;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.ExchangeBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The price service only publishes, so it only declares the exchange it publishes to.
 * Spring's RabbitAdmin creates these in RabbitMQ when the first connection opens.
 */
@Configuration
public class RabbitTopologyConfig {

    @Bean
    public Declarables priceTopology() {
        TopicExchange pricesExchange = ExchangeBuilder.topicExchange(MessagingNames.PRICES_EXCHANGE)
                .durable(true)
                .build();
        return new Declarables(pricesExchange);
    }
}
