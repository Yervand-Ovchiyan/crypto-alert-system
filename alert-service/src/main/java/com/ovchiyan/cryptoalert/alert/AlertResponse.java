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

    public static AlertResponse from(Alert alert) {
        return new AlertResponse(alert.getId(), alert.getSymbol(), alert.getType(),
                Decimals.plain(alert.getThreshold()), alert.getState(), alert.getCreatedAt(),
                alert.getLastTriggeredAt(), alert.getSnoozedUntil());
    }
}
