package com.ovchiyan.cryptoalert.acceptance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** The price service read endpoints against the running demo stack. */
class PricesTest {

    private final SystemClient system = new SystemClient();

    @Test
    void latestPricesAreSampleLabeledForAllThreeCoins() {
        await().atMost(Duration.ofSeconds(15)).untilAsserted(() -> {
            JsonNode latest = system.get(SystemClient.PRICES + "/prices/latest").body();
            assertThat(latest.findValuesAsString("symbol")).containsExactly("BTC", "ETH", "SOL");
            assertThat(latest.findValuesAsString("source")).containsOnly("SAMPLE");
        });
    }

    @Test
    void historyReturnsSavedPricesForOneCoin() {
        await().atMost(Duration.ofSeconds(15)).untilAsserted(() -> {
            SystemClient.Response history = system.get(SystemClient.PRICES + "/prices/BTC/history?minutes=60");
            assertThat(history.status()).isEqualTo(200);
            assertThat(history.body().size()).isPositive();
            assertThat(history.body().findValuesAsString("symbol")).containsOnly("BTC");
        });
    }
}
