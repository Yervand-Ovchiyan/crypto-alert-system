package com.ovchiyan.cryptoalert.price.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ovchiyan.cryptoalert.common.event.PriceSource;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class SamplePriceClientTest {

    private final SamplePriceClient client = new SamplePriceClient(List.of(
            Map.of("BTC", new BigDecimal("100.00"), "ETH", new BigDecimal("10.00")),
            Map.of("BTC", new BigDecimal("101.00"), "ETH", new BigDecimal("11.00")),
            Map.of("BTC", new BigDecimal("102.00"))));

    @Test
    void firstCallReturnsStepOneLabeledSample() {
        PriceQuote quote = client.fetchQuote("BTC");

        assertThat(quote.price()).isEqualTo("100.00");
        assertThat(quote.source()).isEqualTo(PriceSource.SAMPLE);
    }

    @Test
    void eachCallMovesOneStepForward() {
        assertThat(client.fetchQuote("BTC").price()).isEqualTo("100.00");
        assertThat(client.fetchQuote("BTC").price()).isEqualTo("101.00");
        assertThat(client.fetchQuote("BTC").price()).isEqualTo("102.00");
    }

    @Test
    void scriptStartsOverAfterTheLastStep() {
        client.fetchQuote("BTC");
        client.fetchQuote("BTC");
        client.fetchQuote("BTC");

        assertThat(client.fetchQuote("BTC").price()).isEqualTo("100.00");
    }

    @Test
    void coinsAskedOncePerPollStayOnTheSameStep() {
        client.fetchQuote("BTC");
        client.fetchQuote("ETH");

        assertThat(client.fetchQuote("BTC").price()).isEqualTo("101.00");
        assertThat(client.fetchQuote("ETH").price()).isEqualTo("11.00");
    }

    @Test
    void stepWithoutTheCoinIsReportedAsNoPrice() {
        client.fetchQuote("ETH");
        client.fetchQuote("ETH");

        assertThatThrownBy(() -> client.fetchQuote("ETH"))
                .isInstanceOf(PriceUnavailableException.class)
                .hasMessageContaining("step 3");
    }

    @Test
    void emptyScriptIsRefused() {
        assertThatThrownBy(() -> new SamplePriceClient(List.of())).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void readsTheRealSampleFile() {
        SamplePriceClient fromFile = SamplePriceClient.fromFile("sample-prices.json", JsonMapper.builder().build());

        assertThat(fromFile.stepCount()).isEqualTo(20);
        assertThat(fromFile.fetchQuote("BTC").price()).isEqualTo("46800.00");
        assertThat(fromFile.fetchQuote("ETH").price()).isEqualTo("1446.50");
        assertThat(fromFile.fetchQuote("SOL").price()).isEqualTo("57.80");
    }
}
