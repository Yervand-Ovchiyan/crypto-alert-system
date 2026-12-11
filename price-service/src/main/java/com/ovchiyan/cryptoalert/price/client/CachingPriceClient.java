package com.ovchiyan.cryptoalert.price.client;

import com.ovchiyan.cryptoalert.common.event.PriceSource;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Pattern: Proxy (proxy).
 * Wraps the real price client, keeps the last good quote per coin, and returns it labeled CACHED when a call fails.
 * Why: caching and fallback are added without changing the Coinbase client or PriceService.
 */
public class CachingPriceClient implements PriceClient {

    private static final Logger log = LoggerFactory.getLogger(CachingPriceClient.class);

    private final PriceClient realClient;
    private final Map<String, PriceQuote> lastGoodQuotes = new ConcurrentHashMap<>();

    public CachingPriceClient(PriceClient realClient) {
        this.realClient = realClient;
    }

    @Override
    public PriceQuote fetchQuote(String symbol) {
        try {
            PriceQuote quote = realClient.fetchQuote(symbol);
            lastGoodQuotes.put(symbol, quote);
            return quote;
        } catch (PriceUnavailableException e) {
            return cachedQuote(symbol, e);
        }
    }

    private PriceQuote cachedQuote(String symbol, PriceUnavailableException failure) {
        PriceQuote cached = lastGoodQuotes.get(symbol);
        if (cached == null) {
            throw new PriceUnavailableException(failure.getMessage() + " and there is no cached price yet", failure);
        }
        log.warn("{}. Using the cached price {}.", failure.getMessage(), cached.price());
        return new PriceQuote(symbol, cached.price(), PriceSource.CACHED);
    }
}
