package com.ovchiyan.cryptoalert.alert.state;

import com.ovchiyan.cryptoalert.alert.Alert;
import com.ovchiyan.cryptoalert.alert.AlertState;
import com.ovchiyan.cryptoalert.alert.AlertStateException;
import java.time.Instant;

/**
 * Pattern: State (concrete state).
 * ACTIVE: prices are checked. A match moves it to TRIGGERED, and the user can snooze it.
 * Why: refusing to re-arm an alert that is already ACTIVE lives here, not in an if statement.
 */
public final class ActiveState implements AlertState {

    @Override
    public String name() {
        return "ACTIVE";
    }

    @Override
    public boolean checksPrices() {
        return true;
    }

    @Override
    public void trigger(Alert alert, Instant now) {
        alert.setState(AlertState.TRIGGERED);
        alert.setLastTriggeredAt(now);
    }

    @Override
    public void snooze(Alert alert, Instant until) {
        alert.setState(AlertState.SNOOZED);
        alert.setSnoozedUntil(until);
    }

    @Override
    public void rearm(Alert alert) {
        throw new AlertStateException("Alert " + alert.getId() + " is already ACTIVE.");
    }

    @Override
    public void endSnoozeIfOver(Alert alert, Instant now) {
        // Not snoozed, so there is nothing to end.
    }

    @Override
    public String toString() {
        return name();
    }
}
