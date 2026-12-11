package com.ovchiyan.cryptoalert.price;

import com.ovchiyan.cryptoalert.common.event.PriceSource;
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

/** One price the service observed for one coin at one time. These rows are the price history. */
@Entity
@Table(name = "price_observation", indexes = @Index(columnList = "symbol, observed_at"))
public class PriceObservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 10)
    private String symbol;

    // Scale 8 keeps every decimal Coinbase sends. The default would round to 2 decimals.
    @Column(nullable = false, precision = 19, scale = 8)
    private BigDecimal price;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private PriceSource source;

    @Column(nullable = false)
    private Instant observedAt;

    protected PriceObservation() {
        // for JPA
    }

    public PriceObservation(String symbol, BigDecimal price, PriceSource source, Instant observedAt) {
        this.symbol = symbol;
        this.price = price;
        this.source = source;
        this.observedAt = observedAt;
    }

    public Long getId() {
        return id;
    }

    public String getSymbol() {
        return symbol;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public PriceSource getSource() {
        return source;
    }

    public Instant getObservedAt() {
        return observedAt;
    }
}
