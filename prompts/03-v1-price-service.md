# Prompt 03: version 1 price service

## Goal

Build the first working price service: live Coinbase prices, the sample source, the cached fallback, history, the window high, publishing price events, and the read endpoints. This is version 1, so follow the version 1 rules.

## Read first

* `CLAUDE.md`
* `docs/design-decisions.md` sections 4, 5, 6, 7, 12
* Skills `pattern-refactor` (version 1 part), `rabbitmq-conventions`, `spring-boot-4-notes`

## Tasks

1. Before writing code, call `https://api.coinbase.com/v2/prices/BTC-USD/spot` once for real and check the shape matches section 4. Save the real responses for BTC, ETH, and SOL as test fixtures under `price-service/src/test/resources/coinbase/`. If the shape is different, stop and ask.
2. In `common`: the `PriceUpdatedEvent` and `AlertTriggeredEvent` records, the `PriceSource` and `RuleType` enums, and the JSON event publisher from section 7 (this publisher is shared by both versions).
3. Price service, version 1 style: one `PriceService` class with public methods `pollOnce()`, `latestPrices()`, and `history(symbol, minutes)`. It does the HTTP call with `RestClient` and a 3 second timeout, reads the JSON, keeps the last good price per coin for fallback, reads the sample script when `PRICE_SOURCE=sample`, saves history, computes the window high, and publishes one event per coin. A scheduler calls `pollOnce()` at the configured interval.
4. `sample-prices.json` with the script described in section 4. Prices start near today's real prices. Put the exact dip, below, and above values in the step report.
5. The history cleanup job (hourly, older than 24 hours).
6. The two read endpoints.
7. Use an injected `Clock` for all times.

## Done when

* `./mvnw verify` passes.
* Live stack: `docker compose up --build`, then the `crypto.prices` exchange shows about 3 messages every 15 seconds on the management page, and http://localhost:8081/prices/latest shows real prices labeled `LIVE`. Temporarily bind a test queue to `price.*` in the management page, get one message, and paste its JSON in the step report. Delete the test queue after.
* Demo stack: prices change every 3 seconds, are labeled `SAMPLE`, and follow the script.
* With the network call forced to fail (for example a bad host set through config for one run), the service logs a warning and publishes `CACHED` prices after it has had one good price.
* Stack stopped after checking.

## Stop

Print the step report and follow the commit protocol in `CLAUDE.md`.
