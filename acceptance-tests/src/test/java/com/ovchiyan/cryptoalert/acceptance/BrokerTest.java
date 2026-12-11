package com.ovchiyan.cryptoalert.acceptance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** Checks RabbitMQ through its management API (user guest). */
class BrokerTest {

    private static final String PRICE_QUEUE = "alert-service.price-updates";
    private static final String ALERT_QUEUE = "notification-service.alert-triggered";

    private final SystemClient system = new SystemClient();

    @Test
    void bothConsumerQueuesAndBothDeadLetterQueuesExist() {
        assertThat(queues()).containsKeys(PRICE_QUEUE, PRICE_QUEUE + ".dlq", ALERT_QUEUE, ALERT_QUEUE + ".dlq");
    }

    @Test
    void eachConsumerQueueHasAConsumer() {
        // Right after startup the management API may not list consumer counts yet.
        await().atMost(Duration.ofSeconds(30)).pollInterval(Duration.ofSeconds(1)).untilAsserted(() -> {
            Map<String, JsonNode> queues = queues();
            assertThat(queues.get(PRICE_QUEUE).path("consumers").asInt()).isPositive();
            assertThat(queues.get(ALERT_QUEUE).path("consumers").asInt()).isPositive();
        });
    }

    @Test
    void consumerQueuesSendRejectedMessagesToTheDeadLetterExchange() {
        Map<String, JsonNode> queues = queues();

        JsonNode priceArguments = queues.get(PRICE_QUEUE).get("arguments");
        assertThat(priceArguments.get("x-dead-letter-exchange").asString()).isEqualTo("crypto.dlx");
        assertThat(priceArguments.get("x-dead-letter-routing-key").asString()).isEqualTo(PRICE_QUEUE + ".dlq");
        JsonNode alertArguments = queues.get(ALERT_QUEUE).get("arguments");
        assertThat(alertArguments.get("x-dead-letter-exchange").asString()).isEqualTo("crypto.dlx");
        assertThat(alertArguments.get("x-dead-letter-routing-key").asString()).isEqualTo(ALERT_QUEUE + ".dlq");
    }

    @Test
    void brokenPriceMessageEndsUpInTheDeadLetterQueue() {
        // This test leaves one broken message in the dead letter queue. It does no harm and can be
        // inspected on the management page.
        long before = deadLetterCount();

        SystemClient.Response published = system.rabbitPost("/api/exchanges/%2F/crypto.prices/publish",
                "{\"properties\":{\"content_type\":\"application/json\"},\"routing_key\":\"price.BTC\","
                        + "\"payload\":\"{\\\"broken\\\": true}\",\"payload_encoding\":\"string\"}");
        assertThat(published.body().get("routed").asBoolean()).isTrue();

        // The management API refreshes queue counts every few seconds.
        await().atMost(Duration.ofSeconds(30)).pollInterval(Duration.ofSeconds(1)).untilAsserted(() ->
                assertThat(deadLetterCount()).isGreaterThan(before));
    }

    private long deadLetterCount() {
        return system.rabbitGet("/api/queues/%2F/" + PRICE_QUEUE + ".dlq").body().path("messages").asLong();
    }

    private Map<String, JsonNode> queues() {
        SystemClient.Response response = system.rabbitGet("/api/queues");
        assertThat(response.status()).isEqualTo(200);
        Map<String, JsonNode> byName = new HashMap<>();
        for (JsonNode queue : response.body()) {
            byName.put(queue.get("name").asString(), queue);
        }
        return byName;
    }
}
