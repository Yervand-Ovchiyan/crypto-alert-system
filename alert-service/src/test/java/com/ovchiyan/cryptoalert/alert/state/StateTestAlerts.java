package com.ovchiyan.cryptoalert.alert.state;

import com.ovchiyan.cryptoalert.alert.Alert;
import com.ovchiyan.cryptoalert.alert.AlertState;
import com.ovchiyan.cryptoalert.common.event.RuleType;
import java.math.BigDecimal;
import java.time.Instant;

/** Builds plain Alert objects for the state tests. No database needed. */
final class StateTestAlerts {

    static final Instant NOW = Instant.parse("2026-12-10T12:00:00Z");

    private StateTestAlerts() {
    }

    static Alert alertIn(AlertState state) {
        return new Alert("SOL", RuleType.PRICE_ABOVE, new BigDecimal("60"), state, NOW);
    }

    static Alert snoozedUntil(Instant until) {
        Alert alert = alertIn(AlertState.ACTIVE);
        alert.snooze(until);
        return alert;
    }
}
