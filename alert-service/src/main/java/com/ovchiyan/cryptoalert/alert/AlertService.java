package com.ovchiyan.cryptoalert.alert;

import com.ovchiyan.cryptoalert.common.MessagingNames;
import com.ovchiyan.cryptoalert.common.event.AlertTriggeredEvent;
import com.ovchiyan.cryptoalert.common.event.PriceUpdatedEvent;
import com.ovchiyan.cryptoalert.common.event.RuleType;
import com.ovchiyan.cryptoalert.common.messaging.EventPublisher;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Everything about alert rules: create, list, delete, snooze, re-arm, and checking each price
 * event against the rules for that coin. When a rule fires it publishes an alert triggered event.
 */
@Service
public class AlertService {

    private static final Logger log = LoggerFactory.getLogger(AlertService.class);

    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");
    private static final int MIN_SNOOZE_MINUTES = 1;
    private static final int MAX_SNOOZE_MINUTES = 1440;

    private final AlertRepository repository;
    private final EventPublisher eventPublisher;
    private final Clock clock;
    private final List<String> knownSymbols;

    public AlertService(AlertRepository repository,
                        EventPublisher eventPublisher,
                        Clock clock,
                        @Value("${alert.symbols}") List<String> knownSymbols) {
        this.repository = repository;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
        this.knownSymbols = knownSymbols;
    }

    @Transactional
    public AlertResponse createAlert(CreateAlertRequest request) {
        if (request.symbol() == null || !knownSymbols.contains(request.symbol().toUpperCase())) {
            throw new InvalidAlertException("Unknown symbol '" + request.symbol() + "'. Use one of " + knownSymbols + ".");
        }
        String symbol = request.symbol().toUpperCase();

        RuleType type;
        try {
            type = RuleType.valueOf(String.valueOf(request.type()).toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new InvalidAlertException("Unknown type '" + request.type()
                    + "'. Use PRICE_ABOVE, PRICE_BELOW, or PERCENT_DROP.");
        }

        BigDecimal threshold = request.threshold();
        if (threshold == null || threshold.signum() <= 0) {
            throw new InvalidAlertException("Threshold must be above 0.");
        }
        if (type == RuleType.PERCENT_DROP && threshold.compareTo(ONE_HUNDRED) > 0) {
            throw new InvalidAlertException("Threshold for PERCENT_DROP is a percent and must be at most 100.");
        }

        Alert alert = new Alert(symbol, type, threshold, AlertState.ACTIVE, now());
        Alert saved = repository.save(alert);
        log.info("Created alert {}: {} {} {}", saved.getId(), symbol, type, threshold);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<AlertResponse> listAlerts() {
        List<AlertResponse> result = new ArrayList<>();
        for (Alert alert : repository.findAll()) {
            result.add(toResponse(alert));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public AlertResponse getAlert(long id) {
        return toResponse(findAlert(id));
    }

    @Transactional
    public void deleteAlert(long id) {
        Alert alert = findAlert(id);
        repository.delete(alert);
        log.info("Deleted alert {}", id);
    }

    /** ACTIVE or TRIGGERED goes to SNOOZED for the given minutes. */
    @Transactional
    public AlertResponse snooze(long id, int minutes) {
        if (minutes < MIN_SNOOZE_MINUTES || minutes > MAX_SNOOZE_MINUTES) {
            throw new InvalidAlertException("Snooze minutes must be from " + MIN_SNOOZE_MINUTES
                    + " to " + MAX_SNOOZE_MINUTES + ".");
        }
        Alert alert = findAlert(id);
        if (alert.getState() == AlertState.SNOOZED) {
            throw new AlertStateException("Alert " + id + " is already SNOOZED. Re-arm it first.");
        }
        alert.setState(AlertState.SNOOZED);
        alert.setSnoozedUntil(now().plus(Duration.ofMinutes(minutes)));
        log.info("Snoozed alert {} until {}", id, alert.getSnoozedUntil());
        return toResponse(alert);
    }

    /** TRIGGERED or SNOOZED goes back to ACTIVE. */
    @Transactional
    public AlertResponse rearm(long id) {
        Alert alert = findAlert(id);
        if (alert.getState() == AlertState.ACTIVE) {
            throw new AlertStateException("Alert " + id + " is already ACTIVE.");
        }
        alert.setState(AlertState.ACTIVE);
        alert.setSnoozedUntil(null);
        log.info("Re-armed alert {}", id);
        return toResponse(alert);
    }

    /**
     * Checks one price event against the rules for its coin. Expired snoozes go back to ACTIVE
     * first. Every ACTIVE rule that matches goes to TRIGGERED and publishes an alert triggered event.
     */
    @Transactional
    public void evaluate(PriceUpdatedEvent event) {
        Instant now = now();
        List<Alert> alerts = repository.findBySymbolAndStateIn(
                event.symbol(), List.of(AlertState.ACTIVE, AlertState.SNOOZED));

        for (Alert alert : alerts) {
            if (alert.getState() == AlertState.SNOOZED) {
                if (alert.getSnoozedUntil() != null && !alert.getSnoozedUntil().isAfter(now)) {
                    alert.setState(AlertState.ACTIVE);
                    alert.setSnoozedUntil(null);
                    log.info("Snooze ended for alert {}", alert.getId());
                } else {
                    continue;
                }
            }

            BigDecimal price = event.price();
            BigDecimal threshold = alert.getThreshold();
            boolean matches;
            String message;
            switch (alert.getType()) {
                case PRICE_ABOVE -> {
                    matches = price.compareTo(threshold) >= 0;
                    message = event.symbol() + " rose above " + money(threshold) + ". Now " + money(price) + ".";
                }
                case PRICE_BELOW -> {
                    matches = price.compareTo(threshold) <= 0;
                    message = event.symbol() + " fell below " + money(threshold) + ". Now " + money(price) + ".";
                }
                case PERCENT_DROP -> {
                    // Drop percent is (windowHigh minus price) divided by windowHigh, times 100,
                    // rounded to 2 decimals half up.
                    // Multiplying first keeps the math exact until the one rounding step.
                    BigDecimal windowHigh = event.windowHigh();
                    BigDecimal dropPercent = windowHigh.subtract(price)
                            .multiply(ONE_HUNDRED)
                            .divide(windowHigh, 2, RoundingMode.HALF_UP);
                    matches = dropPercent.compareTo(threshold) >= 0;
                    message = event.symbol() + " dropped " + dropPercent.toPlainString() + "% from its "
                            + event.windowMinutes() + " minute high of " + money(windowHigh)
                            + ". Now " + money(price) + ".";
                }
                default -> throw new IllegalStateException("Unknown rule type " + alert.getType());
            }

            if (matches) {
                alert.setState(AlertState.TRIGGERED);
                alert.setLastTriggeredAt(now);

                AlertTriggeredEvent triggered = new AlertTriggeredEvent(
                        UUID.randomUUID(),
                        alert.getId(),
                        alert.getSymbol(),
                        alert.getType(),
                        plain(threshold),
                        price,
                        message,
                        event.source(),
                        now);
                eventPublisher.publish(MessagingNames.ALERTS_EXCHANGE,
                        MessagingNames.alertTriggeredRoutingKey(alert.getSymbol()), triggered);
                log.info("Alert {} fired: {}", alert.getId(), message);
            }
        }
    }

    private Alert findAlert(long id) {
        return repository.findById(id).orElseThrow(() -> new AlertNotFoundException(id));
    }

    private Instant now() {
        // The database keeps microseconds, so responses show the same time that is saved.
        return clock.instant().truncatedTo(ChronoUnit.MICROS);
    }

    private AlertResponse toResponse(Alert alert) {
        return new AlertResponse(
                alert.getId(),
                alert.getSymbol(),
                alert.getType(),
                plain(alert.getThreshold()),
                alert.getState(),
                alert.getCreatedAt(),
                alert.getLastTriggeredAt(),
                alert.getSnoozedUntil());
    }

    /** Dollar text for messages, for example $50,500.00. */
    private String money(BigDecimal amount) {
        DecimalFormat format = new DecimalFormat("$#,##0.00", DecimalFormatSymbols.getInstance(Locale.US));
        format.setRoundingMode(RoundingMode.HALF_UP);
        return format.format(amount);
    }

    /**
     * The database keeps 8 decimals, so 1 comes back as 1.00000000.
     * This drops the extra zeros without switching to scientific notation.
     */
    private BigDecimal plain(BigDecimal value) {
        BigDecimal stripped = value.stripTrailingZeros();
        if (stripped.scale() < 0) {
            return stripped.setScale(0);
        }
        return stripped;
    }
}
