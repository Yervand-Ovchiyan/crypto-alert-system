package com.ovchiyan.cryptoalert.alert;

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

/**
 * Pattern: State (context).
 * An alert rule a user created. Every lifecycle action is passed on to its current state object.
 * Why: the alert never checks which state it is in. The state decides what happens.
 */
@Entity
@Table(name = "alert", indexes = @Index(columnList = "symbol, state"))
public class Alert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 10)
    private String symbol;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RuleType type;

    // Scale 8 keeps the exact threshold the user sent. The default would round to 2 decimals.
    @Column(nullable = false, precision = 19, scale = 8)
    private BigDecimal threshold;

    // Saved as text by AlertStateConverter.
    @Column(nullable = false, length = 20)
    private AlertState state;

    @Column(nullable = false)
    private Instant createdAt;

    private Instant lastTriggeredAt;

    private Instant snoozedUntil;

    protected Alert() {
        // for JPA
    }

    public Alert(String symbol, RuleType type, BigDecimal threshold, AlertState state, Instant createdAt) {
        this.symbol = symbol;
        this.type = type;
        this.threshold = threshold;
        this.state = state;
        this.createdAt = createdAt;
    }

    public boolean checksPrices() {
        return state.checksPrices();
    }

    public void trigger(Instant now) {
        state.trigger(this, now);
    }

    public void snooze(Instant until) {
        state.snooze(this, until);
    }

    public void rearm() {
        state.rearm(this);
    }

    public void endSnoozeIfOver(Instant now) {
        state.endSnoozeIfOver(this, now);
    }

    public Long getId() {
        return id;
    }

    public String getSymbol() {
        return symbol;
    }

    public RuleType getType() {
        return type;
    }

    public BigDecimal getThreshold() {
        return threshold;
    }

    public AlertState getState() {
        return state;
    }

    /** Only the state classes call the setters below, when they move the alert to its next state. */
    public void setState(AlertState state) {
        this.state = state;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getLastTriggeredAt() {
        return lastTriggeredAt;
    }

    public void setLastTriggeredAt(Instant lastTriggeredAt) {
        this.lastTriggeredAt = lastTriggeredAt;
    }

    public Instant getSnoozedUntil() {
        return snoozedUntil;
    }

    public void setSnoozedUntil(Instant snoozedUntil) {
        this.snoozedUntil = snoozedUntil;
    }
}
