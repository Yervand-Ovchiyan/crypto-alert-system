package com.ovchiyan.cryptoalert.price.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ovchiyan.cryptoalert.common.event.PriceSource;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class CachingPriceClientTest {

    /** A stand in for the real client. Set price to null to make the next call fail. */
    private static class FakeClient implements PriceClient {
        String price = "50000.00";
        int calls = 0;

        @Override
        public PriceQuote fetchQuote(String symbol) {
            calls++;
            if (price == null) {
                throw new PriceUnavailableException("Coinbase call for " + symbol + " failed (timeout)");
            }
            return new PriceQuote(symbol, new BigDecimal(price), PriceSource.LIVE);
        }
    }

    private final FakeClient realClient = new FakeClient();
    private final CachingPriceClient proxy = new CachingPriceClient(realClient);

    @Test
    void successPassesTheLiveQuoteThrough() {
        PriceQuote quote = proxy.fetchQuote("BTC");

        assertThat(quote).isEqualTo(new PriceQuote("BTC", new BigDecimal("50000.00"), PriceSource.LIVE));
    }

    @Test
    void everyCallStillGoesToTheRealClient() {
        proxy.fetchQuote("BTC");
        proxy.fetchQuote("BTC");

        assertThat(realClient.calls).isEqualTo(2);
    }

    @Test
    void failureAfterSuccessReturnsTheCachedPriceLabeledCached() {
        proxy.fetchQuote("BTC");
        realClient.price = null;

        PriceQuote quote = proxy.fetchQuote("BTC");

        assertThat(quote).isEqualTo(new PriceQuote("BTC", new BigDecimal("50000.00"), PriceSource.CACHED));
    }

    @Test
    void cacheKeepsTheNewestGoodPrice() {
        proxy.fetchQuote("BTC");
        realClient.price = "50100.00";
        proxy.fetchQuote("BTC");
        realClient.price = null;

        assertThat(proxy.fetchQuote("BTC").price()).isEqualTo("50100.00");
    }

    @Test
    void failureWithNothingCachedIsReportedAsNoPrice() {
        realClient.price = null;

        assertThatThrownBy(() -> proxy.fetchQuote("BTC"))
                .isInstanceOf(PriceUnavailableException.class)
                .hasMessageContaining("no cached price");
    }

    @Test
    void cacheIsKeptPerCoin() {
        proxy.fetchQuote("BTC");
        realClient.price = null;

        assertThatThrownBy(() -> proxy.fetchQuote("ETH")).isInstanceOf(PriceUnavailableException.class);
    }
}
