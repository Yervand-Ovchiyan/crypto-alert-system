package com.ovchiyan.cryptoalert.notification;

import com.ovchiyan.cryptoalert.common.event.PriceSource;
import com.ovchiyan.cryptoalert.common.event.RuleType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** One notification as GET /notifications returns it. */
public record NotificationResponse(
        Long id,
        UUID eventId,
        Long alertId,
        String symbol,
        RuleType ruleType,
        BigDecimal threshold,
        BigDecimal price,
        String message,
        PriceSource priceSource,
        Instant triggeredAt,
        Instant receivedAt) {
}
