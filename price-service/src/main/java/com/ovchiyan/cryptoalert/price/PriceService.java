package com.ovchiyan.cryptoalert.price;

import com.ovchiyan.cryptoalert.common.MessagingNames;
import com.ovchiyan.cryptoalert.common.event.PriceSource;
import com.ovchiyan.cryptoalert.common.event.PriceUpdatedEvent;
import com.ovchiyan.cryptoalert.common.messaging.EventPublisher;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Gets prices, saves them as history, and publishes one price updated event per coin on every poll.
 * Prices come from Coinbase (live mode) or from the sample script (demo mode).
 */
@Service
public class PriceService {

    private static final Logger log = LoggerFactory.getLogger(PriceService.class);

    private static final String CURRENCY = "USD";
    private static final int WINDOW_MINUTES = 60;
    private static final Duration HISTORY_KEPT = Duration.ofHours(24);

    private final PriceObservationRepository repository;
    private final EventPublisher eventPublisher;
    private final JsonMapper jsonMapper;
    private final Clock clock;
    private final List<String> coins;
    private final boolean sampleMode;
    private final RestClient coinbaseClient;

    // Last good Coinbase price per coin, used when a call fails.
    private final Map<String, BigDecimal> lastGoodPrices = new ConcurrentHashMap<>();

    // Demo mode only: every step of the sample script, and the step the next poll uses.
    private final List<JsonNode> sampleSteps = new ArrayList<>();
    private int nextSampleStep = 0;

    public PriceService(PriceObservationRepository repository,
                        EventPublisher eventPublisher,
                        JsonMapper jsonMapper,
                        Clock clock,
                        PriceProperties properties) {
        this.repository = repository;
        this.eventPublisher = eventPublisher;
        this.jsonMapper = jsonMapper;
        this.clock = clock;
        this.coins = properties.coins();

        if ("sample".equalsIgnoreCase(properties.source())) {
            this.sampleMode = true;
        } else if ("coinbase".equalsIgnoreCase(properties.source())) {
            this.sampleMode = false;
        } else {
            throw new IllegalArgumentException(
                    "Unknown price source '" + properties.source() + "'. Use coinbase or sample.");
        }

        // The same timeout covers connecting and reading, so one slow call can not hold up a poll.
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(properties.coinbaseTimeout());
        requestFactory.setReadTimeout(properties.coinbaseTimeout());
        this.coinbaseClient = RestClient.builder()
                .baseUrl(properties.coinbaseUrl())
                .requestFactory(requestFactory)
                .build();

        if (sampleMode) {
            loadSampleSteps(properties.sampleFile());
            log.info("Price source is SAMPLE with {} steps from {}", sampleSteps.size(), properties.sampleFile());
        } else {
            log.info("Price source is Coinbase at {}", properties.coinbaseUrl());
        }
    }

    /**
     * One poll: get a price for every coin, save it, and publish it.
     * synchronized because the sample step counter and the cache are shared between calls.
     */
    public synchronized void pollOnce() {
        JsonNode sampleStep = null;
        if (sampleMode) {
            sampleStep = sampleSteps.get(nextSampleStep);
            nextSampleStep = (nextSampleStep + 1) % sampleSteps.size();
        }

        for (String symbol : coins) {
            BigDecimal price;
            PriceSource source;

            if (sampleMode) {
                JsonNode value = sampleStep.get(symbol);
                if (value == null) {
                    log.warn("Sample script has no price for {} in this step. Skipping {}.", symbol, symbol);
                    continue;
                }
                price = new BigDecimal(value.asString());
                source = PriceSource.SAMPLE;
            } else {
                try {
                    price = fetchCoinbasePrice(symbol);
                    source = PriceSource.LIVE;
                    lastGoodPrices.put(symbol, price);
                } catch (RestClientException | JacksonException | IllegalArgumentException e) {
                    BigDecimal cachedPrice = lastGoodPrices.get(symbol);
                    if (cachedPrice == null) {
                        log.warn("Coinbase call for {} failed ({}) and there is no cached price yet. Skipping {}.",
                                symbol, e.getMessage(), symbol);
                        continue;
                    }
                    log.warn("Coinbase call for {} failed ({}). Using the cached price {}.",
                            symbol, e.getMessage(), cachedPrice);
                    price = cachedPrice;
                    source = PriceSource.CACHED;
                }
            }

            saveAndPublish(symbol, price, source);
        }
    }

    /** The latest saved price for each coin. A coin with no saved price yet is left out. */
    public List<PriceResponse> latestPrices() {
        List<PriceResponse> result = new ArrayList<>();
        for (String symbol : coins) {
            Optional<PriceObservation> latest = repository.findFirstBySymbolOrderByObservedAtDesc(symbol);
            if (latest.isPresent()) {
                result.add(toResponse(latest.get()));
            }
        }
        return result;
    }

    /** Saved prices for one coin from the last given number of minutes, oldest first. */
    public List<PriceResponse> history(String symbol, int minutes) {
        Instant since = clock.instant().minus(Duration.ofMinutes(minutes));
        List<PriceResponse> result = new ArrayList<>();
        for (PriceObservation observation : repository
                .findBySymbolAndObservedAtGreaterThanEqualOrderByObservedAtAsc(symbol.toUpperCase(), since)) {
            result.add(toResponse(observation));
        }
        return result;
    }

    /** Deletes saved prices older than 24 hours. Returns how many rows were deleted. */
    @Transactional
    public int deleteOldHistory() {
        Instant cutoff = clock.instant().minus(HISTORY_KEPT);
        int deleted = repository.deleteObservedBefore(cutoff);
        log.info("Deleted {} saved prices older than {}", deleted, cutoff);
        return deleted;
    }

    private BigDecimal fetchCoinbasePrice(String symbol) {
        String body = coinbaseClient.get()
                .uri("/v2/prices/{symbol}-USD/spot", symbol)
                .retrieve()
                .body(String.class);

        // Coinbase sends { "data": { "amount": "50085.625", "base": "BTC", "currency": "USD" } }.
        // The amount is a string, so it goes straight into a BigDecimal with no rounding.
        JsonNode amount = jsonMapper.readTree(body).path("data").path("amount");
        if (!amount.isString()) {
            throw new IllegalArgumentException("Coinbase response has no data.amount: " + body);
        }
        return new BigDecimal(amount.asString());
    }

    private void saveAndPublish(String symbol, BigDecimal price, PriceSource source) {
        // The database keeps microseconds, so the event gets the same time the history shows.
        Instant now = clock.instant().truncatedTo(ChronoUnit.MICROS);
        repository.save(new PriceObservation(symbol, price, source, now));

        // The window includes the price just saved, so the high is never below the current price.
        Instant windowStart = now.minus(Duration.ofMinutes(WINDOW_MINUTES));
        BigDecimal windowHigh = repository.findHighestPriceSince(symbol, windowStart);
        if (windowHigh == null || windowHigh.compareTo(price) <= 0) {
            windowHigh = price;
        } else {
            windowHigh = plain(windowHigh);
        }

        PriceUpdatedEvent event = new PriceUpdatedEvent(
                UUID.randomUUID(),
                symbol,
                price,
                CURRENCY,
                windowHigh,
                WINDOW_MINUTES,
                source,
                now);
        eventPublisher.publish(MessagingNames.PRICES_EXCHANGE, MessagingNames.priceRoutingKey(symbol), event);
        log.info("Published {} {} {} (window high {})", symbol, price, source, event.windowHigh());
    }

    private PriceResponse toResponse(PriceObservation observation) {
        return new PriceResponse(
                observation.getSymbol(),
                plain(observation.getPrice()),
                CURRENCY,
                observation.getSource(),
                observation.getObservedAt());
    }

    /**
     * The database keeps 8 decimals, so 46800 comes back as 46800.00000000.
     * This drops the extra zeros without switching to scientific notation (4.68E+4).
     */
    private BigDecimal plain(BigDecimal value) {
        BigDecimal stripped = value.stripTrailingZeros();
        if (stripped.scale() < 0) {
            return stripped.setScale(0);
        }
        return stripped;
    }

    private void loadSampleSteps(String sampleFile) {
        try (InputStream input = new ClassPathResource(sampleFile).getInputStream()) {
            JsonNode root = jsonMapper.readTree(input);
            if (!root.isArray() || root.isEmpty()) {
                throw new IllegalStateException(sampleFile + " must be a JSON array with at least one step");
            }
            for (JsonNode step : root) {
                sampleSteps.add(step);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not read " + sampleFile, e);
        }
    }
}
