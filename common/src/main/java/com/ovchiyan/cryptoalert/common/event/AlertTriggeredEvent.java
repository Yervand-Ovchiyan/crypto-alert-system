package com.ovchiyan.cryptoalert.common.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Published by the alert service when a rule fires. priceSource is copied from the price event. */
public record AlertTriggeredEvent(
        UUID eventId,
        Long alertId,
        String symbol,
        RuleType ruleType,
        BigDecimal threshold,
        BigDecimal price,
        String message,
        PriceSource priceSource,
        Instant triggeredAt) {
}
