package com.ovchiyan.cryptoalert.alert.state;

import com.ovchiyan.cryptoalert.alert.Alert;
import com.ovchiyan.cryptoalert.alert.AlertState;
import com.ovchiyan.cryptoalert.alert.AlertStateException;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Pattern: State (concrete state).
 * SNOOZED: prices are not checked until snoozedUntil. Then it goes back to ACTIVE, or the user re-arms it sooner.
 * Why: the snooze timing rules live in one class.
 */
public final class SnoozedState implements AlertState {

    private static final Logger log = LoggerFactory.getLogger(SnoozedState.class);

    @Override
    public String name() {
        return "SNOOZED";
    }

    @Override
    public boolean checksPrices() {
        return false;
    }

    @Override
    public void trigger(Alert alert, Instant now) {
        throw new AlertStateException("Alert " + alert.getId() + " is SNOOZED and does not check prices.");
    }

    @Override
    public void snooze(Alert alert, Instant until) {
        throw new AlertStateException("Alert " + alert.getId() + " is already SNOOZED. Re-arm it first.");
    }

    @Override
    public void rearm(Alert alert) {
        wakeUp(alert);
    }

    /** The snooze is over when snoozedUntil is now or earlier. */
    @Override
    public void endSnoozeIfOver(Alert alert, Instant now) {
        Instant until = alert.getSnoozedUntil();
        if (until != null && !until.isAfter(now)) {
            wakeUp(alert);
            log.info("Snooze ended for alert {}", alert.getId());
        }
    }

    private void wakeUp(Alert alert) {
        alert.setState(AlertState.ACTIVE);
        alert.setSnoozedUntil(null);
    }

    @Override
    public String toString() {
        return name();
    }
}
