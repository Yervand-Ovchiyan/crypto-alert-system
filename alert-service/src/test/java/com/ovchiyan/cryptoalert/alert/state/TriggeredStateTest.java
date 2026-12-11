package com.ovchiyan.cryptoalert.alert.state;

import static com.ovchiyan.cryptoalert.alert.state.StateTestAlerts.NOW;
import static com.ovchiyan.cryptoalert.alert.state.StateTestAlerts.alertIn;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ovchiyan.cryptoalert.alert.Alert;
import com.ovchiyan.cryptoalert.alert.AlertState;
import com.ovchiyan.cryptoalert.alert.AlertStateException;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class TriggeredStateTest {

    private final Alert alert = alertIn(AlertState.TRIGGERED);

    @Test
    void doesNotCheckPrices() {
        assertThat(alert.checksPrices()).isFalse();
    }

    @Test
    void triggerIsNotAllowedSoItNeverFiresTwice() {
        assertThatThrownBy(() -> alert.trigger(NOW)).isInstanceOf(AlertStateException.class);
        assertThat(alert.getLastTriggeredAt()).isNull();
    }

    @Test
    void snoozeMovesToSnoozed() {
        alert.snooze(NOW.plus(Duration.ofMinutes(5)));

        assertThat(alert.getState()).isEqualTo(AlertState.SNOOZED);
        assertThat(alert.getSnoozedUntil()).isEqualTo(NOW.plus(Duration.ofMinutes(5)));
    }

    @Test
    void rearmMovesToActive() {
        alert.rearm();

        assertThat(alert.getState()).isEqualTo(AlertState.ACTIVE);
        assertThat(alert.getSnoozedUntil()).isNull();
    }

    @Test
    void snoozeExpiryChangesNothing() {
        alert.endSnoozeIfOver(NOW);

        assertThat(alert.getState()).isEqualTo(AlertState.TRIGGERED);
    }
}
