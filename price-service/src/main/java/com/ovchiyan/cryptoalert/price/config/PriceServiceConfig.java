package com.ovchiyan.cryptoalert.price.config;

import com.ovchiyan.cryptoalert.common.messaging.EventPublisher;
import com.ovchiyan.cryptoalert.price.PriceProperties;
import java.time.Clock;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

@Configuration
@EnableConfigurationProperties(PriceProperties.class)
public class PriceServiceConfig {

    /** All times come from this clock, so tests can replace it with a fixed one. */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    /** The shared publisher from common, using the JsonMapper that Spring Boot sets up. */
    @Bean
    public EventPublisher eventPublisher(RabbitTemplate rabbitTemplate, JsonMapper jsonMapper) {
        return new EventPublisher(rabbitTemplate, jsonMapper);
    }
}
