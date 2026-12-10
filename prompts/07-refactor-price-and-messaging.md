# Prompt 07: refactor the price client and the consumers

## Goal

Start version 2. In the price service, split the price source into an Adapter and a caching Proxy. In `common`, replace the two repeated consumer bodies with one Template Method base class. Behavior does not change.

## Read first

* `CLAUDE.md`
* `docs/design-decisions.md` sections 4, 7, 11, 12
* Skills `pattern-refactor` and `rabbitmq-conventions`

## Tasks

1. Adapter: a `PriceClient` interface that returns our own price quote record. `CoinbasePriceClient` calls Coinbase and turns its JSON into the record. `SamplePriceClient` reads the script and implements the same interface. Config picks one by `PRICE_SOURCE`.
2. Proxy: `CachingPriceClient` implements `PriceClient`, wraps the real client, saves the last good quote per coin, and returns it labeled `CACHED` when the real call fails. When nothing is cached it reports that no price is available, and the poller skips that coin.
3. `PriceService` keeps its package and public methods. It now uses the `PriceClient` interface and no longer knows about Coinbase JSON, caching, or the sample file.
4. Template Method: an abstract base consumer in `common` with one final method that runs receive, validate, handle, acknowledge as described in section 7, and the reject rules. The price event consumer and the alert event consumer each extend it and only write validate and handle. Delete the repeated code.
5. Pattern header Javadoc on every class in these three patterns.
6. Unit tests: the adapter with the saved fixtures, the sample client stepping and looping, the proxy (success, failure with cache, failure without cache), and the base consumer (ack, broken JSON, invalid event, handler failure) using a small test subclass.

## Done when

* `git diff --stat v1 -- acceptance-tests` prints nothing.
* `./mvnw verify` passes.
* With the demo stack up, `./mvnw verify -Pacceptance` passes. Stack stopped after.
* With the live stack up, real prices still arrive labeled `LIVE`. Stack stopped after.

## Stop

Print the step report and follow the commit protocol in `CLAUDE.md`.
