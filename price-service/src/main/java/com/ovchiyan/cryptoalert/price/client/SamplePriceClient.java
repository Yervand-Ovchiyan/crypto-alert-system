package com.ovchiyan.cryptoalert.price.client;

import com.ovchiyan.cryptoalert.common.event.PriceSource;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.core.io.ClassPathResource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Pattern: Adapter (adapter).
 * Hands out the scripted demo prices one step at a time as PriceQuotes labeled SAMPLE.
 * Why: demo mode uses the same PriceClient interface, so PriceService can not tell the sources apart.
 */
public class SamplePriceClient implements PriceClient {

    private final List<Map<String, BigDecimal>> steps;

    // The step each coin gets next. A poll asks for every coin once, so all coins stay on the same step.
    private final Map<String, Integer> nextStep = new HashMap<>();

    public SamplePriceClient(List<Map<String, BigDecimal>> steps) {
        if (steps.isEmpty()) {
            throw new IllegalArgumentException("The sample script needs at least one step");
        }
        this.steps = List.copyOf(steps);
    }

    /** Reads the script from a JSON array on the classpath, one object of coin prices per step. */
    public static SamplePriceClient fromFile(String sampleFile, JsonMapper jsonMapper) {
        try (InputStream input = new ClassPathResource(sampleFile).getInputStream()) {
            List<Map<String, BigDecimal>> steps = new ArrayList<>();
            for (JsonNode step : jsonMapper.readTree(input)) {
                steps.add(readStep(step));
            }
            return new SamplePriceClient(steps);
        } catch (IOException e) {
            throw new IllegalStateException("Could not read " + sampleFile, e);
        }
    }

    public int stepCount() {
        return steps.size();
    }

    /** Returns this coin's price in its next step. After the last step the script starts over. */
    @Override
    public synchronized PriceQuote fetchQuote(String symbol) {
        int step = nextStep.getOrDefault(symbol, 0);
        nextStep.put(symbol, (step + 1) % steps.size());
        BigDecimal price = steps.get(step).get(symbol);
        if (price == null) {
            throw new PriceUnavailableException("Sample script has no price for " + symbol + " in step " + (step + 1));
        }
        return new PriceQuote(symbol, price, PriceSource.SAMPLE);
    }

    private static Map<String, BigDecimal> readStep(JsonNode step) {
        Map<String, BigDecimal> prices = new HashMap<>();
        for (Map.Entry<String, JsonNode> coin : step.properties()) {
            prices.put(coin.getKey(), new BigDecimal(coin.getValue().asString()));
        }
        return prices;
    }
}
