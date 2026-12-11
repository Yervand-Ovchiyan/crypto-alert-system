# Context and requirements

## Context

The crypto alert system watches the prices of three coins (BTC, ETH, SOL), checks them against alert rules that a user creates, and shows the alerts that fire on a small live page.

It is read only. There is no trading, no wallets, and no real money. It reads public prices and sends alerts. That is all.

This is Part 2 of my CS 2026 final: the distributed application. It is three Spring Boot services that talk through RabbitMQ, and one Docker Compose command starts all of them.

| Service | Port | What it does |
|---|---|---|
| price service | 8081 | polls coin prices and publishes price updated events |
| alert service | 8082 | holds the REST API for alert rules, checks each price event against the rules, and publishes alert triggered events |
| notification service | 8083 | saves fired alerts and shows them on the live page |

The assignment asks for three kinds of integration. Each one has a clear home:

| Integration | What we use | Where it lives |
|---|---|---|
| An open public API | Coinbase spot price API (`GET https://api.coinbase.com/v2/prices/{SYMBOL}-USD/spot`, no key) | price service |
| A REST API we create | the alert rules API (`/alerts`) with Swagger UI | alert service |
| A message broker | RabbitMQ with two topic exchanges and a dead letter exchange | between all three services |

The system has two modes. Live mode uses real Coinbase prices. Demo mode uses a scripted list of sample prices every 3 seconds, so alerts fire within a minute for a demo or a test.

## Functional requirements

Each requirement is one sentence that a test can check.

| ID | Requirement |
|---|---|
| FR1 | In live mode, the price service gets the USD spot price of BTC, ETH, and SOL from Coinbase every 15 seconds. |
| FR2 | On every poll, the price service publishes one price updated event per coin with the price, the 60 minute window high, the source label, and the time. |
| FR3 | When a Coinbase call fails or takes longer than 3 seconds, the price service uses the last good price for that coin labeled `CACHED`, or skips that coin for this poll if it has no cached price. |
| FR4 | The price service saves every price it observes and deletes saved prices older than 24 hours once an hour. |
| FR5 | `GET /prices/latest` returns the latest price per coin with its source and time, and `GET /prices/{symbol}/history?minutes=60` returns the saved prices for one coin. |
| FR6 | In demo mode, the price service reads the next price for each coin from a scripted sample file every 3 seconds, starts over at the end, and labels the events `SAMPLE`. |
| FR7 | A user can create an alert rule with a coin, a rule type (`PRICE_ABOVE`, `PRICE_BELOW`, or `PERCENT_DROP`), and a threshold, and the new rule starts in the ACTIVE state. |
| FR8 | A user can list all alert rules and view one rule by its id. |
| FR9 | A user can delete an alert rule. |
| FR10 | A user can snooze a rule for 1 to 1440 minutes, and the rule goes back to ACTIVE when the snooze time has passed and the next price event for that coin arrives. |
| FR11 | A user can re-arm a TRIGGERED or SNOOZED rule, which puts it back in the ACTIVE state. |
| FR12 | The alert service answers bad input with 400, an unknown id with 404, and a not allowed state change with 409, each as a `ProblemDetail` body. |
| FR13 | For each price event, the alert service checks every ACTIVE rule for that coin, and when a rule matches it moves the rule to TRIGGERED and publishes an alert triggered event with a plain message. |
| FR14 | A TRIGGERED rule does not fire again until a user re-arms it. |
| FR15 | The alert service shows its REST API in Swagger UI at `/swagger-ui.html`. |
| FR16 | The notification service saves each alert triggered event and prints one console line for it: `[ALERT] <message> (source: <label>)`. |
| FR17 | The notification service acknowledges and ignores an alert triggered event whose `eventId` it has already saved. |
| FR18 | `GET /notifications?limit=50` returns saved notifications newest first, 50 by default and at most 200. |
| FR19 | The live page at http://localhost:8083 shows each notification with its coin, message, time, and source label, refreshes every 3 seconds, and links to Swagger UI when there are no notifications yet. |
| FR20 | A consumer rejects a message that has broken JSON, has invalid fields, or fails while being handled, and RabbitMQ moves it to that queue's dead letter queue. |

## Non functional requirements

| ID | Requirement |
|---|---|
| NFR1 | One command starts the whole system: `docker compose up --build`. |
| NFR2 | Each service owns its own H2 database on its own Docker volume, and no service reads another service's database. |
| NFR3 | Services only talk to each other through RabbitMQ events. |
| NFR4 | The system keeps working when the Coinbase API fails or is slow, by using cached prices labeled `CACHED`. Live mode never makes up a price. |
| NFR5 | Demo mode runs without an internet connection. |
| NFR6 | Every price event, alert, and notification carries its source label (`LIVE`, `CACHED`, or `SAMPLE`), so sample data is never shown as live data. |
| NFR7 | Prices use exact decimal math (`BigDecimal`), never `double`. |
| NFR8 | Unit tests run with `./mvnw verify` and need no Docker. Acceptance tests run with `./mvnw verify -Pacceptance` against the running demo stack. |
| NFR9 | Rules, prices, and notifications survive a restart of the containers, because each database file is on a named volume. |
