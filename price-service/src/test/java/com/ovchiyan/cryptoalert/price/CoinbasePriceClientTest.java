package com.ovchiyan.cryptoalert.price;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ovchiyan.cryptoalert.common.event.PriceSource;
import com.ovchiyan.cryptoalert.price.client.CoinbasePriceClient;
import com.ovchiyan.cryptoalert.price.client.PriceQuote;
import com.ovchiyan.cryptoalert.price.client.PriceUnavailableException;
import java.time.Duration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/**
 * The Coinbase adapter against the fake Coinbase server, which serves the saved real responses.
 * This test sits in the price package so it can share FakeCoinbaseServer with the version 1 tests.
 */
class CoinbasePriceClientTest {

    private static FakeCoinbaseServer coinbase;

    private CoinbasePriceClient client;

    @BeforeAll
    static void startServer() {
        coinbase = FakeCoinbaseServer.start();
    }

    @AfterAll
    static void stopServer() {
        coinbase.stop();
    }

    @BeforeEach
    void setUp() {
        coinbase.setMode(FakeCoinbaseServer.Mode.OK);
        client = new CoinbasePriceClient(coinbase.url(), Duration.ofMillis(200), JsonMapper.builder().build());
    }

    @Test
    void readsTheAmountFromTheSavedResponseExactlyAndLabelsItLive() {
        PriceQuote quote = client.fetchQuote("BTC");

        assertThat(quote.symbol()).isEqualTo("BTC");
        assertThat(quote.price()).isEqualTo("46791.205");
        assertThat(quote.source()).isEqualTo(PriceSource.LIVE);
    }

    @Test
    void eachCoinReadsItsOwnPair() {
        assertThat(client.fetchQuote("ETH").price()).isEqualTo("1446.645");
        assertThat(client.fetchQuote("SOL").price()).isEqualTo("57.81");
    }

    @Test
    void serverErrorIsReportedAsNoPrice() {
        coinbase.setMode(FakeCoinbaseServer.Mode.SERVER_ERROR);

        assertThatThrownBy(() -> client.fetchQuote("BTC"))
                .isInstanceOf(PriceUnavailableException.class)
                .hasMessageContaining("BTC");
    }

    @Test
    void slowerThanTheTimeoutIsReportedAsNoPrice() {
        coinbase.setMode(FakeCoinbaseServer.Mode.SLOW);

        assertThatThrownBy(() -> client.fetchQuote("BTC")).isInstanceOf(PriceUnavailableException.class);
    }

    @Test
    void responseWithoutAmountIsReportedAsNoPrice() {
        coinbase.setMode(FakeCoinbaseServer.Mode.NO_AMOUNT);

        assertThatThrownBy(() -> client.fetchQuote("BTC")).isInstanceOf(PriceUnavailableException.class);
    }

    @Test
    void unreachableServerIsReportedAsNoPrice() {
        CoinbasePriceClient nowhere = new CoinbasePriceClient("http://localhost:1", Duration.ofMillis(200),
                JsonMapper.builder().build());

        assertThatThrownBy(() -> nowhere.fetchQuote("BTC")).isInstanceOf(PriceUnavailableException.class);
    }
}
