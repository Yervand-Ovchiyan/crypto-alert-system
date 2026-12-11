package com.ovchiyan.cryptoalert.alert;

import com.ovchiyan.cryptoalert.alert.rule.AlertRule;
import com.ovchiyan.cryptoalert.alert.rule.AlertRuleFactory;
import com.ovchiyan.cryptoalert.common.MessagingNames;
import com.ovchiyan.cryptoalert.common.event.AlertTriggeredEvent;
import com.ovchiyan.cryptoalert.common.event.PriceUpdatedEvent;
import com.ovchiyan.cryptoalert.common.messaging.EventPublisher;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Pattern: Facade (facade).
 * The one entry point for alert rules. The REST controller and the price consumer only call this class.
 * Why: it hides the rule factory, the rules, the states, the repository, and the publisher behind short methods.
 */
@Service
public class AlertService {

    private static final Logger log = LoggerFactory.getLogger(AlertService.class);

    private static final int MIN_SNOOZE_MINUTES = 1;
    private static final int MAX_SNOOZE_MINUTES = 1440;

    private final AlertRepository repository;
    private final AlertRuleFactory ruleFactory;
    private final EventPublisher eventPublisher;
    private final Clock clock;
    private final List<String> knownSymbols;

    public AlertService(AlertRepository repository,
                        AlertRuleFactory ruleFactory,
                        EventPublisher eventPublisher,
                        Clock clock,
                        @Value("${alert.symbols}") List<String> knownSymbols) {
        this.repository = repository;
        this.ruleFactory = ruleFactory;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
        this.knownSymbols = knownSymbols;
    }

    @Transactional
    public AlertResponse createAlert(CreateAlertRequest request) {
        String symbol = knownSymbol(request.symbol());
        AlertRule rule = ruleFactory.fromRequest(request.type(), request.threshold());
        Alert alert = repository.save(new Alert(symbol, rule.type(), rule.threshold(), AlertState.ACTIVE, now()));
        log.info("Created alert {}: {} {} {}", alert.getId(), symbol, rule.type(), rule.threshold());
        return AlertResponse.from(alert);
    }

    @Transactional(readOnly = true)
    public List<AlertResponse> listAlerts() {
        return repository.findAll().stream().map(AlertResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public AlertResponse getAlert(long id) {
        return AlertResponse.from(findAlert(id));
    }

    @Transactional
    public void deleteAlert(long id) {
        repository.delete(findAlert(id));
        log.info("Deleted alert {}", id);
    }

    /** Snoozes the alert for 1 to 1440 minutes. Its state decides whether that is allowed. */
    @Transactional
    public AlertResponse snooze(long id, int minutes) {
        if (minutes < MIN_SNOOZE_MINUTES || minutes > MAX_SNOOZE_MINUTES) {
            throw new InvalidAlertException("Snooze minutes must be from " + MIN_SNOOZE_MINUTES
                    + " to " + MAX_SNOOZE_MINUTES + ".");
        }
        Alert alert = findAlert(id);
        alert.snooze(now().plus(Duration.ofMinutes(minutes)));
        log.info("Snoozed alert {} until {}", id, alert.getSnoozedUntil());
        return AlertResponse.from(alert);
    }

    /** Sets the alert back to ACTIVE. Its state decides whether that is allowed. */
    @Transactional
    public AlertResponse rearm(long id) {
        Alert alert = findAlert(id);
        alert.rearm();
        log.info("Re-armed alert {}", id);
        return AlertResponse.from(alert);
    }

    /**
     * Checks one price event against the alerts for its coin. Expired snoozes wake up first.
     * Every alert that checks prices and whose rule matches fires.
     */
    @Transactional
    public void evaluate(PriceUpdatedEvent event) {
        Instant now = now();
        for (Alert alert : repository.findBySymbolAndStateIn(
                event.symbol(), List.of(AlertState.ACTIVE, AlertState.SNOOZED))) {
            alert.endSnoozeIfOver(now);
            if (alert.checksPrices()) {
                ruleFactory.create(alert.getType(), alert.getThreshold())
                        .check(event)
                        .ifPresent(message -> fire(alert, event, message, now));
            }
        }
    }

    private void fire(Alert alert, PriceUpdatedEvent event, String message, Instant now) {
        alert.trigger(now);
        AlertTriggeredEvent triggered = new AlertTriggeredEvent(UUID.randomUUID(), alert.getId(), alert.getSymbol(),
                alert.getType(), Decimals.plain(alert.getThreshold()), event.price(), message, event.source(), now);
        eventPublisher.publish(MessagingNames.ALERTS_EXCHANGE,
                MessagingNames.alertTriggeredRoutingKey(alert.getSymbol()), triggered);
        log.info("Alert {} fired: {}", alert.getId(), message);
    }

    /** Symbols are case insensitive and stored in upper case. */
    private String knownSymbol(String symbol) {
        String upper = String.valueOf(symbol).toUpperCase(Locale.ROOT);
        if (symbol == null || !knownSymbols.contains(upper)) {
            throw new InvalidAlertException("Unknown symbol '" + symbol + "'. Use one of " + knownSymbols + ".");
        }
        return upper;
    }

    private Alert findAlert(long id) {
        return repository.findById(id).orElseThrow(() -> new AlertNotFoundException(id));
    }

    private Instant now() {
        // The database keeps microseconds, so responses show the same time that is saved.
        return clock.instant().truncatedTo(ChronoUnit.MICROS);
    }
}
