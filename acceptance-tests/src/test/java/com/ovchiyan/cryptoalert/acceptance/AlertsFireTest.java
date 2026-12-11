package com.ovchiyan.cryptoalert.acceptance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/**
 * The full path through all three services: rules created in the alert service fire on the
 * sample prices and show up in the notification service. Uses the sample script values from
 * section 4 of docs/design-decisions.md. One loop of the script is 60 seconds.
 */
class AlertsFireTest {

    private final SystemClient system = new SystemClient();

    @AfterEach
    void cleanUp() {
        system.deleteCreatedRules();
    }

    @Test
    void threeSampleRulesAllFireAndShowUpAsNotificationsWithin90Seconds() {
        long btc = system.createRule("BTC", "PERCENT_DROP", "1").get("id").asLong();
        long eth = system.createRule("ETH", "PRICE_BELOW", "1400").get("id").asLong();
        long sol = system.createRule("SOL", "PRICE_ABOVE", "60").get("id").asLong();

        await().atMost(Duration.ofSeconds(90)).pollInterval(Duration.ofSeconds(2)).untilAsserted(() ->
                assertThat(notifiedAlertIds()).contains(btc, eth, sol));

        // Match by alertId: the demo database may already hold notifications from earlier runs.
        for (JsonNode notification : notifications()) {
            long alertId = notification.get("alertId").asLong();
            if (alertId == btc || alertId == eth || alertId == sol) {
                assertThat(notification.get("priceSource").asString()).isEqualTo("SAMPLE");
            }
        }
    }

    @Test
    void eachFiredRuleIsNowTriggered() {
        long btc = system.createRule("BTC", "PERCENT_DROP", "1").get("id").asLong();
        long eth = system.createRule("ETH", "PRICE_BELOW", "1400").get("id").asLong();
        long sol = system.createRule("SOL", "PRICE_ABOVE", "60").get("id").asLong();

        await().atMost(Duration.ofSeconds(90)).pollInterval(Duration.ofSeconds(2)).untilAsserted(() -> {
            assertThat(stateOf(btc)).isEqualTo("TRIGGERED");
            assertThat(stateOf(eth)).isEqualTo("TRIGGERED");
            assertThat(stateOf(sol)).isEqualTo("TRIGGERED");
        });

        JsonNode rule = system.get(SystemClient.ALERTS + "/alerts/" + btc).body();
        assertThat(Instant.parse(rule.get("lastTriggeredAt").asString()))
                .isAfterOrEqualTo(Instant.parse(rule.get("createdAt").asString()));
    }

    private String stateOf(long id) {
        return system.get(SystemClient.ALERTS + "/alerts/" + id).body().get("state").asString();
    }

    private List<Long> notifiedAlertIds() {
        List<Long> ids = new ArrayList<>();
        for (JsonNode notification : notifications()) {
            ids.add(notification.get("alertId").asLong());
        }
        return ids;
    }

    private JsonNode notifications() {
        SystemClient.Response response = system.get(SystemClient.NOTIFICATIONS + "/notifications?limit=200");
        assertThat(response.status()).isEqualTo(200);
        return response.body();
    }
}
