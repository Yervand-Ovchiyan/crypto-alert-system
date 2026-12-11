package com.ovchiyan.cryptoalert.notification.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class NotificationServiceConfig {

    /** All times come from this clock, so tests can replace it with a fixed one. */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
