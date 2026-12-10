package com.ovchiyan.cryptoalert.common;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class MessagingNamesTest {

    @Test
    void priceRoutingKeyPutsSymbolAfterPrefix() {
        assertThat(MessagingNames.priceRoutingKey("BTC")).isEqualTo("price.BTC");
    }

    @Test
    void alertTriggeredRoutingKeyPutsSymbolAfterPrefix() {
        assertThat(MessagingNames.alertTriggeredRoutingKey("SOL")).isEqualTo("alert.triggered.SOL");
    }

    @Test
    void deadLetterQueuesUseQueueNamePlusSuffix() {
        assertThat(MessagingNames.PRICE_UPDATES_DLQ).isEqualTo("alert-service.price-updates.dlq");
        assertThat(MessagingNames.ALERT_TRIGGERED_DLQ).isEqualTo("notification-service.alert-triggered.dlq");
    }
}
