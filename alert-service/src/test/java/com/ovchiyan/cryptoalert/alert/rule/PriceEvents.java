package com.ovchiyan.cryptoalert.alert.rule;

import com.ovchiyan.cryptoalert.common.event.PriceSource;
import com.ovchiyan.cryptoalert.common.event.PriceUpdatedEvent;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Builds price events for the rule tests. */
final class PriceEvents {

    private PriceEvents() {
    }

    static PriceUpdatedEvent price(String symbol, String price, String windowHigh) {
        return new PriceUpdatedEvent(UUID.randomUUID(), symbol, new BigDecimal(price), "USD",
                new BigDecimal(windowHigh), 60, PriceSource.SAMPLE, Instant.parse("2026-12-10T12:00:00Z"));
    }
}
