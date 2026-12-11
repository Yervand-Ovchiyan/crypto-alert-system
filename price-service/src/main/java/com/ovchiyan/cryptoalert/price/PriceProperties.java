package com.ovchiyan.cryptoalert.price;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings under "price" in application.yml.
 * source is "coinbase" or "sample". The poll interval is read by PriceScheduler directly.
 */
@ConfigurationProperties("price")
public record PriceProperties(
        String source,
        List<String> coins,
        String coinbaseUrl,
        Duration coinbaseTimeout,
        String sampleFile) {
}
