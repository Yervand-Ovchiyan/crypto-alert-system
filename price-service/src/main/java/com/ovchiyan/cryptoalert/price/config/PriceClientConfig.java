package com.ovchiyan.cryptoalert.price.config;

import com.ovchiyan.cryptoalert.price.PriceProperties;
import com.ovchiyan.cryptoalert.price.client.CachingPriceClient;
import com.ovchiyan.cryptoalert.price.client.CoinbasePriceClient;
import com.ovchiyan.cryptoalert.price.client.PriceClient;
import com.ovchiyan.cryptoalert.price.client.SamplePriceClient;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

/** Builds the one PriceClient bean that PriceService uses, picked by the price.source setting. */
@Configuration
public class PriceClientConfig {

    private static final Logger log = LoggerFactory.getLogger(PriceClientConfig.class);

    @Bean
    public PriceClient priceClient(PriceProperties properties, JsonMapper jsonMapper) {
        return switch (properties.source().toLowerCase(Locale.ROOT)) {
            case "coinbase" -> coinbaseClient(properties, jsonMapper);
            case "sample" -> sampleClient(properties, jsonMapper);
            default -> throw new IllegalArgumentException(
                    "Unknown price source '" + properties.source() + "'. Use coinbase or sample.");
        };
    }

    /** Live prices go through the caching proxy, so a failed call can fall back to the last good price. */
    private PriceClient coinbaseClient(PriceProperties properties, JsonMapper jsonMapper) {
        log.info("Price source is Coinbase at {}", properties.coinbaseUrl());
        return new CachingPriceClient(
                new CoinbasePriceClient(properties.coinbaseUrl(), properties.coinbaseTimeout(), jsonMapper));
    }

    /** The sample script never fails, so it needs no cache. */
    private PriceClient sampleClient(PriceProperties properties, JsonMapper jsonMapper) {
        SamplePriceClient client = SamplePriceClient.fromFile(properties.sampleFile(), jsonMapper);
        log.info("Price source is SAMPLE with {} steps from {}", client.stepCount(), properties.sampleFile());
        return client;
    }
}
