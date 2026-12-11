package com.ovchiyan.cryptoalert.alert.state;

import static com.ovchiyan.cryptoalert.alert.state.StateTestAlerts.NOW;
import static com.ovchiyan.cryptoalert.alert.state.StateTestAlerts.snoozedUntil;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ovchiyan.cryptoalert.alert.Alert;
import com.ovchiyan.cryptoalert.alert.AlertState;
import com.ovchiyan.cryptoalert.alert.AlertStateException;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class SnoozedStateTest {

    private final Instant until = NOW.plus(Duration.ofMinutes(10));
    private final Alert alert = snoozedUntil(until);

    @Test
    void doesNotCheckPrices() {
        assertThat(alert.checksPrices()).isFalse();
    }

    @Test
    void triggerIsNotAllowed() {
        assertThatThrownBy(() -> alert.trigger(NOW)).isInstanceOf(AlertStateException.class);
    }

    @Test
    void snoozeAgainIsNotAllowed() {
        assertThatThrownBy(() -> alert.snooze(until.plus(Duration.ofMinutes(5))))
                .isInstanceOf(AlertStateException.class)
                .hasMessageContaining("already SNOOZED");
        assertThat(alert.getSnoozedUntil()).isEqualTo(until);
    }

    @Test
    void rearmMovesToActiveAndClearsTheSnoozeTime() {
        alert.rearm();

        assertThat(alert.getState()).isEqualTo(AlertState.ACTIVE);
        assertThat(alert.getSnoozedUntil()).isNull();
    }

    @Test
    void staysSnoozedBeforeTheSnoozeTime() {
        alert.endSnoozeIfOver(until.minusSeconds(1));

        assertThat(alert.getState()).isEqualTo(AlertState.SNOOZED);
        assertThat(alert.getSnoozedUntil()).isEqualTo(until);
    }

    @Test
    void wakesUpExactlyAtTheSnoozeTime() {
        alert.endSnoozeIfOver(until);

        assertThat(alert.getState()).isEqualTo(AlertState.ACTIVE);
        assertThat(alert.getSnoozedUntil()).isNull();
    }

    @Test
    void wakesUpAfterTheSnoozeTime() {
        alert.endSnoozeIfOver(until.plusSeconds(60));

        assertThat(alert.getState()).isEqualTo(AlertState.ACTIVE);
    }
}
