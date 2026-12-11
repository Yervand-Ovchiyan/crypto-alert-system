package com.ovchiyan.cryptoalert.alert;

import com.ovchiyan.cryptoalert.common.event.RuleType;
import java.math.BigDecimal;
import java.time.Instant;

/** One alert rule as the REST API returns it. */
public record AlertResponse(
        Long id,
        String symbol,
        RuleType type,
        BigDecimal threshold,
        AlertState state,
        Instant createdAt,
        Instant lastTriggeredAt,
        Instant snoozedUntil) {
}
