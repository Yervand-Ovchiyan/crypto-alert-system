package com.ovchiyan.cryptoalert.price.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Turns on the @Scheduled methods in PriceScheduler.
 * The test profile sets price.scheduling.enabled to false, so tests never poll on their own.
 */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "price.scheduling.enabled", havingValue = "true", matchIfMissing = true)
public class SchedulingConfig {
}
