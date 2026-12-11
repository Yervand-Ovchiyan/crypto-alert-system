package com.ovchiyan.cryptoalert.price;

import com.ovchiyan.cryptoalert.common.event.PriceSource;
import java.math.BigDecimal;
import java.time.Instant;

/** One price as the read endpoints return it. */
public record PriceResponse(String symbol, BigDecimal price, String currency, PriceSource source, Instant observedAt) {
}
