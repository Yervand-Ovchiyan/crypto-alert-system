package com.ovchiyan.cryptoalert.acceptance;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * The REST API of the alert service against the running stack.
 * The rules here use an ETH price far below the sample script, so they never fire on their own.
 */
class RuleLifecycleTest {

    private static final String NEVER_FIRES = "1000";

    private final SystemClient system = new SystemClient();

    @AfterEach
    void cleanUp() {
        system.deleteCreatedRules();
    }

    @Test
    void createdRuleIsActiveAndShowsInTheList() {
        long id = system.createRule("ETH", "PRICE_BELOW", NEVER_FIRES).get("id").asLong();

        SystemClient.Response one = system.get(SystemClient.ALERTS + "/alerts/" + id);
        assertThat(one.status()).isEqualTo(200);
        assertThat(one.body().get("state").asString()).isEqualTo("ACTIVE");

        SystemClient.Response list = system.get(SystemClient.ALERTS + "/alerts");
        assertThat(list.status()).isEqualTo(200);
        assertThat(list.body().findValues("id")).extracting(node -> node.asLong()).contains(id);
    }

    @Test
    void snoozeMovesRuleToSnoozedAndRearmMovesItBackToActive() {
        long id = system.createRule("ETH", "PRICE_BELOW", NEVER_FIRES).get("id").asLong();

        SystemClient.Response snoozed = system.post(SystemClient.ALERTS + "/alerts/" + id + "/snooze?minutes=10");
        assertThat(snoozed.status()).isEqualTo(200);
        assertThat(snoozed.body().get("state").asString()).isEqualTo("SNOOZED");
        assertThat(snoozed.body().get("snoozedUntil").isNull()).isFalse();

        SystemClient.Response rearmed = system.post(SystemClient.ALERTS + "/alerts/" + id + "/rearm");
        assertThat(rearmed.status()).isEqualTo(200);
        assertThat(rearmed.body().get("state").asString()).isEqualTo("ACTIVE");
    }

    @Test
    void deleteReturns204AndThenTheRuleIs404() {
        long id = system.createRule("ETH", "PRICE_BELOW", NEVER_FIRES).get("id").asLong();

        assertThat(system.delete(SystemClient.ALERTS + "/alerts/" + id).status()).isEqualTo(204);
        assertThat(system.get(SystemClient.ALERTS + "/alerts/" + id).status()).isEqualTo(404);
    }

    @Test
    void unknownSymbolReturns400Problem() {
        SystemClient.Response response = system.post(SystemClient.ALERTS + "/alerts",
                "{ \"symbol\": \"DOGE\", \"type\": \"PRICE_ABOVE\", \"threshold\": 1 }");

        assertThat(response.status()).isEqualTo(400);
        assertThat(response.contentType()).startsWith("application/problem+json");
    }

    @Test
    void rearmingAnActiveRuleReturns409Problem() {
        long id = system.createRule("ETH", "PRICE_BELOW", NEVER_FIRES).get("id").asLong();

        SystemClient.Response response = system.post(SystemClient.ALERTS + "/alerts/" + id + "/rearm");

        assertThat(response.status()).isEqualTo(409);
        assertThat(response.contentType()).startsWith("application/problem+json");
    }
}
