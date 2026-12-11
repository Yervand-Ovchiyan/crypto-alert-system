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

    public static NotificationResponse from(Notification notification) {
        return new NotificationResponse(notification.getId(), notification.getEventId(), notification.getAlertId(),
                notification.getSymbol(), notification.getRuleType(), plain(notification.getThreshold()),
                plain(notification.getPrice()), notification.getMessage(), notification.getPriceSource(),
                notification.getTriggeredAt(), notification.getReceivedAt());
    }

    /**
     * The database keeps 8 decimals, so 60 comes back as 60.00000000.
     * This drops the extra zeros without switching to scientific notation.
     */
    private static BigDecimal plain(BigDecimal value) {
        BigDecimal stripped = value.stripTrailingZeros();
        if (stripped.scale() < 0) {
            return stripped.setScale(0);
        }
        return stripped;
    }
}
