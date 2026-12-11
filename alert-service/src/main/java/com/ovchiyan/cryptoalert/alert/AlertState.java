package com.ovchiyan.cryptoalert.alert;

import com.fasterxml.jackson.annotation.JsonValue;
import com.ovchiyan.cryptoalert.alert.state.ActiveState;
import com.ovchiyan.cryptoalert.alert.state.SnoozedState;
import com.ovchiyan.cryptoalert.alert.state.TriggeredState;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;

/**
 * Pattern: State (state).
 * One step of an alert's lifecycle. It decides whether prices are checked and which actions are allowed.
 * Why: each state owns its own rules, so no code asks "which state is this?" with an if statement.
 */
@Schema(type = "string", allowableValues = {"ACTIVE", "TRIGGERED", "SNOOZED"})
public interface AlertState {

    // The three states. They hold no data, so one shared object per state is enough, like enum values.
    AlertState ACTIVE = new ActiveState();
    AlertState TRIGGERED = new TriggeredState();
    AlertState SNOOZED = new SnoozedState();

    /** The name saved in the database and shown in JSON, for example ACTIVE. */
    @JsonValue
    String name();

    /** Whether price events are checked against the alert's rule. */
    boolean checksPrices();

    /** The rule matched a price. */
    void trigger(Alert alert, Instant now);

    /** The user snoozed the alert until the given time. */
    void snooze(Alert alert, Instant until);

    /** The user re-armed the alert. */
    void rearm(Alert alert);

    /** Called on every price event for the coin. Only SNOOZED does something: it wakes up when its time has passed. */
    void endSnoozeIfOver(Alert alert, Instant now);

    /** The state with this name, for reading it back from the database. */
    static AlertState fromName(String name) {
        return List.of(ACTIVE, TRIGGERED, SNOOZED).stream()
                .filter(state -> state.name().equals(name))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown alert state " + name));
    }
}
