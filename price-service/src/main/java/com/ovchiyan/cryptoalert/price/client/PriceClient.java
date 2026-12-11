package com.ovchiyan.cryptoalert.price.client;

/**
 * Pattern: Adapter (target) and Proxy (subject).
 * The one way PriceService asks for a price, whatever the source is.
 * Why: PriceService never sees Coinbase JSON, the sample file, or the cache.
 */
public interface PriceClient {

    /** The current price of one coin. Throws PriceUnavailableException when there is none. */
    PriceQuote fetchQuote(String symbol);
}
