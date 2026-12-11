package com.ovchiyan.cryptoalert.notification;

import com.ovchiyan.cryptoalert.common.event.AlertTriggeredEvent;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Saves fired alerts once each and returns the newest ones for the list endpoint and the live page. */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private static final int DEFAULT_LIMIT = 50;
    private static final int MAX_LIMIT = 200;

    private final NotificationRepository repository;
    private final Clock clock;

    public NotificationService(NotificationRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    /**
     * Saves the event and prints one [ALERT] line.
     * Returns false and does nothing if an event with the same eventId is already saved.
     * Not @Transactional on purpose: each repository call runs in its own transaction, so a
     * caught unique key clash does not leave a failed transaction behind that breaks on commit.
     */
    public boolean record(AlertTriggeredEvent event) {
        if (repository.existsByEventId(event.eventId())) {
            log.info("Event {} is already saved. Ignoring the duplicate.", event.eventId());
            return false;
        }

        // The database keeps microseconds, so the response shows the same time that is saved.
        Notification notification = Notification.from(event, clock.instant().truncatedTo(ChronoUnit.MICROS));
        try {
            // saveAndFlush runs the insert now, so a unique key clash is caught here and not at commit.
            repository.saveAndFlush(notification);
        } catch (DataIntegrityViolationException e) {
            // Two copies of the same event arrived at the same moment and the other one won.
            log.info("Event {} was saved by another delivery. Ignoring the duplicate.", event.eventId());
            return false;
        }

        log.info("[ALERT] {} (source: {})", event.message(), event.priceSource());
        return true;
    }

    /** The newest notifications first. limit defaults to 50 and is kept between 1 and 200. */
    @Transactional(readOnly = true)
    public List<NotificationResponse> recent(int limit) {
        int size = limit < 1 ? DEFAULT_LIMIT : Math.min(limit, MAX_LIMIT);
        Sort newestFirst = Sort.by(Sort.Direction.DESC, "triggeredAt").and(Sort.by(Sort.Direction.DESC, "id"));
        return repository.findAll(PageRequest.of(0, size, newestFirst)).stream()
                .map(NotificationResponse::from)
                .toList();
    }
}
