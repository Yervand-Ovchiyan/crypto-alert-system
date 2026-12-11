package com.ovchiyan.cryptoalert.price.client;

import com.ovchiyan.cryptoalert.common.event.PriceSource;
import java.math.BigDecimal;
import java.time.Duration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Pattern: Adapter (adapter).
 * Calls the Coinbase spot price API and turns its JSON into a PriceQuote labeled LIVE.
 * Why: Coinbase's response shape stays inside this one class.
 */
public class CoinbasePriceClient implements PriceClient {

    private final RestClient restClient;
    private final JsonMapper jsonMapper;

    public CoinbasePriceClient(String baseUrl, Duration timeout, JsonMapper jsonMapper) {
        // The same timeout covers connecting and reading, so one slow call can not hold up a poll.
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(timeout);
        requestFactory.setReadTimeout(timeout);
        this.restClient = RestClient.builder().baseUrl(baseUrl).requestFactory(requestFactory).build();
        this.jsonMapper = jsonMapper;
    }

    @Override
    public PriceQuote fetchQuote(String symbol) {
        try {
            return new PriceQuote(symbol, readAmount(callCoinbase(symbol)), PriceSource.LIVE);
        } catch (RestClientException | JacksonException | IllegalArgumentException e) {
            throw new PriceUnavailableException("Coinbase call for " + symbol + " failed (" + e.getMessage() + ")", e);
        }
    }

    private String callCoinbase(String symbol) {
        return restClient.get()
                .uri("/v2/prices/{symbol}-USD/spot", symbol)
                .retrieve()
                .body(String.class);
    }

    /**
     * Coinbase sends { "data": { "amount": "50085.625", "base": "BTC", "currency": "USD" } }.
     * The amount is a string, so it goes straight into a BigDecimal with no rounding.
     */
    private BigDecimal readAmount(String body) {
        JsonNode amount = jsonMapper.readTree(body).path("data").path("amount");
        if (!amount.isString()) {
            throw new IllegalArgumentException("response has no data.amount: " + body);
        }
        return new BigDecimal(amount.asString());
    }
}
