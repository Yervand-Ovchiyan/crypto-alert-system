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

class ActiveStateTest {

    private final Alert alert = alertIn(AlertState.ACTIVE);

    @Test
    void checksPrices() {
        assertThat(alert.checksPrices()).isTrue();
    }

    @Test
    void triggerMovesToTriggeredAndSetsTheTime() {
        alert.trigger(NOW);

        assertThat(alert.getState()).isEqualTo(AlertState.TRIGGERED);
        assertThat(alert.getLastTriggeredAt()).isEqualTo(NOW);
    }

    @Test
    void snoozeMovesToSnoozedUntilTheGivenTime() {
        alert.snooze(NOW.plus(Duration.ofMinutes(10)));

        assertThat(alert.getState()).isEqualTo(AlertState.SNOOZED);
        assertThat(alert.getSnoozedUntil()).isEqualTo(NOW.plus(Duration.ofMinutes(10)));
    }

    @Test
    void rearmIsNotAllowed() {
        assertThatThrownBy(alert::rearm).isInstanceOf(AlertStateException.class).hasMessageContaining("already ACTIVE");
        assertThat(alert.getState()).isEqualTo(AlertState.ACTIVE);
    }

    @Test
    void snoozeExpiryChangesNothing() {
        alert.endSnoozeIfOver(NOW);

        assertThat(alert.getState()).isEqualTo(AlertState.ACTIVE);
    }
}
