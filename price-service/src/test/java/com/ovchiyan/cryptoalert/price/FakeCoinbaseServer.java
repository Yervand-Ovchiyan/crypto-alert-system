package com.ovchiyan.cryptoalert.price;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * A stand in for the Coinbase spot price API, built on the JDK's own HttpServer.
 * It serves the saved real responses from src/test/resources/coinbase/ on a random local port,
 * so tests never call the real Coinbase.
 */
class FakeCoinbaseServer {

    enum Mode { OK, SERVER_ERROR, SLOW, NO_AMOUNT }

    private final HttpServer server;
    private final ExecutorService executor = Executors.newCachedThreadPool();
    private volatile Mode mode = Mode.OK;

    private FakeCoinbaseServer(HttpServer server) {
        this.server = server;
    }

    static FakeCoinbaseServer start() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            FakeCoinbaseServer fake = new FakeCoinbaseServer(server);
            server.createContext("/v2/prices/", fake::handle);
            // One thread per request, so a slow answer never holds up the next request.
            server.setExecutor(fake.executor);
            server.start();
            return fake;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    String url() {
        return "http://localhost:" + server.getAddress().getPort();
    }

    void setMode(Mode mode) {
        this.mode = mode;
    }

    void stop() {
        server.stop(0);
        executor.shutdownNow();
    }

    private void handle(HttpExchange exchange) throws IOException {
        // Path looks like /v2/prices/BTC-USD/spot
        String pair = exchange.getRequestURI().getPath().split("/")[3];
        switch (mode) {
            case OK -> send(exchange, 200, fixture(pair));
            case SERVER_ERROR -> send(exchange, 500, "{\"errors\":[{\"id\":\"internal_server_error\"}]}");
            case NO_AMOUNT -> send(exchange, 200, "{\"data\":{\"base\":\"BTC\",\"currency\":\"USD\"}}");
            case SLOW -> {
                try {
                    // Much longer than the 200 ms timeout the tests set.
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                send(exchange, 200, fixture(pair));
            }
        }
    }

    private String fixture(String pair) throws IOException {
        try (InputStream input = getClass().getResourceAsStream("/coinbase/" + pair + "-spot.json")) {
            if (input == null) {
                throw new IllegalStateException("No fixture for " + pair);
            }
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private void send(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        try {
            exchange.sendResponseHeaders(status, bytes.length);
            try (OutputStream output = exchange.getResponseBody()) {
                output.write(bytes);
            }
        } catch (IOException e) {
            // The client gave up after its timeout and closed the connection. That is expected in SLOW mode.
        } finally {
            exchange.close();
        }
    }
}
