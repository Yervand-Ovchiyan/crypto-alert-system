package com.ovchiyan.cryptoalert.price;

import com.ovchiyan.cryptoalert.common.MessagingNames;
import com.ovchiyan.cryptoalert.common.event.PriceUpdatedEvent;
import com.ovchiyan.cryptoalert.common.messaging.EventPublisher;
import com.ovchiyan.cryptoalert.price.client.PriceClient;
import com.ovchiyan.cryptoalert.price.client.PriceQuote;
import com.ovchiyan.cryptoalert.price.client.PriceUnavailableException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Gets a price for every coin from the PriceClient, saves it as history, and publishes one
 * price updated event per coin. It does not know whether prices come from Coinbase, the cache, or the sample script.
 */
@Service
public class PriceService {

    private static final Logger log = LoggerFactory.getLogger(PriceService.class);

    private static final String CURRENCY = "USD";
    private static final int WINDOW_MINUTES = 60;
    private static final Duration HISTORY_KEPT = Duration.ofHours(24);

    private final PriceObservationRepository repository;
    private final EventPublisher eventPublisher;
    private final PriceClient priceClient;
    private final Clock clock;
    private final List<String> coins;

    public PriceService(PriceObservationRepository repository,
                        EventPublisher eventPublisher,
                        PriceClient priceClient,
                        Clock clock,
                        PriceProperties properties) {
        this.repository = repository;
        this.eventPublisher = eventPublisher;
        this.priceClient = priceClient;
        this.clock = clock;
        this.coins = properties.coins();
    }

    /** One poll: get a price for every coin, save it, and publish it. synchronized so two polls never overlap. */
    public synchronized void pollOnce() {
        for (String symbol : coins) {
            try {
                saveAndPublish(priceClient.fetchQuote(symbol));
            } catch (PriceUnavailableException e) {
                log.warn("No price for {} this poll: {}. Skipping {}.", symbol, e.getMessage(), symbol);
            }
        }
    }

    /** The latest saved price for each coin. A coin with no saved price yet is left out. */
    public List<PriceResponse> latestPrices() {
        return coins.stream()
                .flatMap(symbol -> repository.findFirstBySymbolOrderByObservedAtDesc(symbol).stream())
                .map(this::toResponse)
                .toList();
    }

    /** Saved prices for one coin from the last given number of minutes, oldest first. */
    public List<PriceResponse> history(String symbol, int minutes) {
        Instant since = clock.instant().minus(Duration.ofMinutes(minutes));
        return repository.findBySymbolAndObservedAtGreaterThanEqualOrderByObservedAtAsc(symbol.toUpperCase(Locale.ROOT), since)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    /** Deletes saved prices older than 24 hours. Returns how many rows were deleted. */
    @Transactional
    public int deleteOldHistory() {
        Instant cutoff = clock.instant().minus(HISTORY_KEPT);
        int deleted = repository.deleteObservedBefore(cutoff);
        log.info("Deleted {} saved prices older than {}", deleted, cutoff);
        return deleted;
    }

    private void saveAndPublish(PriceQuote quote) {
        // The database keeps microseconds, so the event gets the same time the history shows.
        Instant now = clock.instant().truncatedTo(ChronoUnit.MICROS);
        repository.save(new PriceObservation(quote.symbol(), quote.price(), quote.source(), now));

        PriceUpdatedEvent event = new PriceUpdatedEvent(UUID.randomUUID(), quote.symbol(), quote.price(), CURRENCY,
                windowHigh(quote, now), WINDOW_MINUTES, quote.source(), now);
        eventPublisher.publish(MessagingNames.PRICES_EXCHANGE, MessagingNames.priceRoutingKey(quote.symbol()), event);
        log.info("Published {} {} {} (window high {})", quote.symbol(), quote.price(), quote.source(), event.windowHigh());
    }

    /** The highest price in the last 60 minutes. The window includes the price just saved. */
    private BigDecimal windowHigh(PriceQuote quote, Instant now) {
        Instant windowStart = now.minus(Duration.ofMinutes(WINDOW_MINUTES));
        BigDecimal highest = repository.findHighestPriceSince(quote.symbol(), windowStart);
        if (highest == null || highest.compareTo(quote.price()) <= 0) {
            return quote.price();
        }
        return plain(highest);
    }

    private PriceResponse toResponse(PriceObservation observation) {
        return new PriceResponse(observation.getSymbol(), plain(observation.getPrice()), CURRENCY,
                observation.getSource(), observation.getObservedAt());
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
}
