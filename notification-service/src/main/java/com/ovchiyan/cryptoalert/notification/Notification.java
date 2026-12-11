package com.ovchiyan.cryptoalert.notification;

import com.ovchiyan.cryptoalert.common.event.AlertTriggeredEvent;
import com.ovchiyan.cryptoalert.common.event.PriceSource;
import com.ovchiyan.cryptoalert.common.event.RuleType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * One fired alert, saved from an alert triggered event.
 * eventId is unique, so the same event can never be saved twice.
 */
@Entity
@Table(name = "notification", indexes = @Index(columnList = "triggered_at"))
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private UUID eventId;

    @Column(nullable = false)
    private Long alertId;

    @Column(nullable = false, length = 10)
    private String symbol;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RuleType ruleType;

    @Column(nullable = false, precision = 19, scale = 8)
    private BigDecimal threshold;

    @Column(nullable = false, precision = 19, scale = 8)
    private BigDecimal price;

    @Column(nullable = false, length = 500)
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private PriceSource priceSource;

    @Column(nullable = false)
    private Instant triggeredAt;

    @Column(nullable = false)
    private Instant receivedAt;

    protected Notification() {
        // for JPA
    }

    /** A new notification for an alert triggered event, received at the given time. */
    public static Notification from(AlertTriggeredEvent event, Instant receivedAt) {
        return new Notification(event.eventId(), event.alertId(), event.symbol(), event.ruleType(),
                event.threshold(), event.price(), event.message(), event.priceSource(), event.triggeredAt(),
                receivedAt);
    }

    public Notification(UUID eventId, Long alertId, String symbol, RuleType ruleType, BigDecimal threshold,
                        BigDecimal price, String message, PriceSource priceSource, Instant triggeredAt,
                        Instant receivedAt) {
        this.eventId = eventId;
        this.alertId = alertId;
        this.symbol = symbol;
        this.ruleType = ruleType;
        this.threshold = threshold;
        this.price = price;
        this.message = message;
        this.priceSource = priceSource;
        this.triggeredAt = triggeredAt;
        this.receivedAt = receivedAt;
    }

    public Long getId() {
        return id;
    }

    public UUID getEventId() {
        return eventId;
    }

    public Long getAlertId() {
        return alertId;
    }

    public String getSymbol() {
        return symbol;
    }

    public RuleType getRuleType() {
        return ruleType;
    }

    public BigDecimal getThreshold() {
        return threshold;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public String getMessage() {
        return message;
    }

    public PriceSource getPriceSource() {
        return priceSource;
    }

    public Instant getTriggeredAt() {
        return triggeredAt;
    }

    public Instant getReceivedAt() {
        return receivedAt;
    }
}
