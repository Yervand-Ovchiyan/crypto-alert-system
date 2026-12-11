package com.ovchiyan.cryptoalert.common.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Published by the price service once per coin on every poll.
 * windowHigh is the highest price for the coin in the last windowMinutes, including this price.
 */
public record PriceUpdatedEvent(
        UUID eventId,
        String symbol,
        BigDecimal price,
        String currency,
        BigDecimal windowHigh,
        int windowMinutes,
        PriceSource source,
        Instant observedAt) {
}
