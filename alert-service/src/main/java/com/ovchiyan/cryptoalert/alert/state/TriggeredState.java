package com.ovchiyan.cryptoalert.alert.state;

import com.ovchiyan.cryptoalert.alert.Alert;
import com.ovchiyan.cryptoalert.alert.AlertState;
import com.ovchiyan.cryptoalert.alert.AlertStateException;
import java.time.Instant;

/**
 * Pattern: State (concrete state).
 * TRIGGERED: the rule fired and prices are no longer checked. The user can re-arm or snooze it.
 * Why: this state is what stops an alert from firing again on every price event.
 */
public final class TriggeredState implements AlertState {

    @Override
    public String name() {
        return "TRIGGERED";
    }

    @Override
    public boolean checksPrices() {
        return false;
    }

    @Override
    public void trigger(Alert alert, Instant now) {
        throw new AlertStateException("Alert " + alert.getId() + " is already TRIGGERED.");
    }

    @Override
    public void snooze(Alert alert, Instant until) {
        alert.setState(AlertState.SNOOZED);
        alert.setSnoozedUntil(until);
    }

    @Override
    public void rearm(Alert alert) {
        alert.setState(AlertState.ACTIVE);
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
