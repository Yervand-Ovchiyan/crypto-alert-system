package com.ovchiyan.cryptoalert.acceptance;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Talks to the running demo stack over HTTP with Java's HttpClient.
 * It remembers every rule it creates, so deleteCreatedRules() can clean up after each test.
 */
class SystemClient {

    static final String PRICES = "http://localhost:8081";
    static final String ALERTS = "http://localhost:8082";
    static final String NOTIFICATIONS = "http://localhost:8083";
    static final String RABBITMQ = "http://localhost:15672";

    private static final String RABBITMQ_LOGIN = "guest:guest";

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private final List<Long> createdRuleIds = new ArrayList<>();

    record Response(int status, String contentType, JsonNode body) {
    }

    /** Creates a rule, checks it got 201, and remembers it for cleanup. */
    JsonNode createRule(String symbol, String type, String threshold) {
        String json = "{ \"symbol\": \"" + symbol + "\", \"type\": \"" + type + "\", \"threshold\": " + threshold + " }";
        Response response = post(ALERTS + "/alerts", json);
        assertThat(response.status()).as("create %s %s %s", symbol, type, threshold).isEqualTo(201);
        createdRuleIds.add(response.body().get("id").asLong());
        return response.body();
    }

    void deleteCreatedRules() {
        for (Long id : createdRuleIds) {
            // 404 is fine: the test may have deleted it already.
            send(HttpRequest.newBuilder(URI.create(ALERTS + "/alerts/" + id)).DELETE());
        }
        createdRuleIds.clear();
    }

    Response get(String url) {
        return send(HttpRequest.newBuilder(URI.create(url)).GET());
    }

    Response post(String url) {
        return send(HttpRequest.newBuilder(URI.create(url)).POST(HttpRequest.BodyPublishers.noBody()));
    }

    Response post(String url, String json) {
        return send(HttpRequest.newBuilder(URI.create(url))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json)));
    }

    Response delete(String url) {
        return send(HttpRequest.newBuilder(URI.create(url)).DELETE());
    }

    /** GET on the RabbitMQ management API with the guest login. */
    Response rabbitGet(String path) {
        return send(HttpRequest.newBuilder(URI.create(RABBITMQ + path)).header("Authorization", basicAuth()).GET());
    }

    /** POST on the RabbitMQ management API with the guest login. */
    Response rabbitPost(String path, String json) {
        return send(HttpRequest.newBuilder(URI.create(RABBITMQ + path))
                .header("Authorization", basicAuth())
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json)));
    }

    private String basicAuth() {
        return "Basic " + Base64.getEncoder().encodeToString(RABBITMQ_LOGIN.getBytes(StandardCharsets.UTF_8));
    }

    private Response send(HttpRequest.Builder builder) {
        try {
            HttpResponse<String> response = httpClient.send(
                    builder.timeout(Duration.ofSeconds(10)).build(), HttpResponse.BodyHandlers.ofString());
            String body = response.body();
            JsonNode json = body == null || body.isBlank() ? null : jsonMapper.readTree(body);
            String contentType = response.headers().firstValue("Content-Type").orElse("");
            return new Response(response.statusCode(), contentType, json);
        } catch (IOException e) {
            throw new IllegalStateException("Is the demo stack running? " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
