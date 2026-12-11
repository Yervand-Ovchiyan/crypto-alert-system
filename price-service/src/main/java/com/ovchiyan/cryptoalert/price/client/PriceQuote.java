package com.ovchiyan.cryptoalert.price.client;

import com.ovchiyan.cryptoalert.common.event.PriceSource;
import java.math.BigDecimal;

/** One USD price for one coin and where it came from. This is our own shape, not Coinbase's. */
public record PriceQuote(String symbol, BigDecimal price, PriceSource source) {
}
