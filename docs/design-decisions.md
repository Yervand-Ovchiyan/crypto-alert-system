# Crypto alert system design decisions

This file is the source of truth for Part 2 of the CS 2026 final. Every prompt in `prompts/` points to sections of this file. If code and this file disagree, this file wins. If this file is unclear or silent on something that matters, ask (see the question protocol in `CLAUDE.md`).

## 1. What the system is

A read only crypto price alert system built as three services that talk through RabbitMQ.

* The price service polls a public price API and publishes price events.
* The alert service holds our REST API for alert rules, checks each price event against the rules, and publishes an event when a rule fires.
* The notification service records fired alerts and shows them on a small live page.

No wallets, no trading, no real money. It is a data pipeline and alert system, not a trading app.

It is the distributed part of the assignment. It covers all three required integrations: an open public API (Coinbase), a REST API we create (alert service), and a message broker (RabbitMQ). One command starts everything.

## 2. Stack

| Item | Choice |
|---|---|
| JDK used to build | Java 25 |
| Compile target | `<maven.compiler.release>21</maven.compiler.release>` |
| Framework | Spring Boot 4.1, latest patch release at scaffold time |
| Build | Maven with the wrapper, one parent pom and five modules |
| Broker | RabbitMQ 4 with the management plugin (`rabbitmq:4-management`) |
| Messaging library | Spring AMQP (the version Boot 4.1 manages) |
| Database | one H2 database per service, through Spring Data JPA, file mode on a Docker volume |
| REST docs | Swagger UI on the alert service through springdoc, if a springdoc version supports Boot 4.1. If not, ask. |
| Tests | JUnit, AssertJ, Mockito, Awaitility (acceptance module only) |
| Diagrams | PlantUML |
| CI | GitHub Actions, runs `./mvnw -B verify` (unit tests only) |
| Java package | `com.ovchiyan.cryptoalert` |

No other libraries without asking first.

## 3. Modules and boundaries

```
crypto-alert-system/
  pom.xml                 parent pom
  docker-compose.yml
  docker-compose.demo.yml
  common/                 event records, enums, messaging names, base consumer, event publisher
  price-service/          port 8081
  alert-service/          port 8082
  notification-service/   port 8083
  acceptance-tests/       end to end tests against the running system
  docs/  prompts/  README.md
```

| Service | Owns (its own database) | Publishes | Consumes | HTTP |
|---|---|---|---|---|
| price service | latest prices, 24 hours of price history | price updated events | nothing | read only price endpoints |
| alert service | alert rules and their state | alert triggered events | price updated events | the REST API for rules, Swagger UI |
| notification service | notification history | nothing | alert triggered events | notification list, the live page |

Rules for `common`: event records, shared enums, exchange and queue names, the abstract base consumer, and the JSON event publisher. No business logic, no database code, no Spring Boot app class.

No service reads another service's database. Services only talk through RabbitMQ events. The browser page only calls the notification service it was loaded from.

Packages: `com.ovchiyan.cryptoalert.common`, `.price`, `.alert`, `.notification`, `.acceptance`.

## 4. Price service

**Coins:** BTC, ETH, SOL (configurable list, these three by default).

**Public API:** `GET https://api.coinbase.com/v2/prices/{SYMBOL}-USD/spot`. No key. Confirmed working from Ero's network on 2026-12-09. Response shape:

```json
{ "data": { "amount": "50085.625", "base": "BTC", "currency": "USD" } }
```

The amount is a string. Parse it to `BigDecimal`. Never use `double` for prices anywhere in the system.

**Polling:** every 15 seconds in live mode, every 3 seconds in demo mode. One call per coin per poll. 3 second timeout on each call.

**Price sources:**

* `PRICE_SOURCE=coinbase` (default): real prices from Coinbase. Events are labeled `LIVE`.
* `PRICE_SOURCE=sample`: a scripted list of prices from `sample-prices.json` in the price service resources. Each poll moves one step forward and the list loops. Events are labeled `SAMPLE`. Prices start near the real prices on the day this is built.

The sample script must include, within each loop of about 60 seconds at 3 second polling:

* a BTC dip of at least 2 percent from its high
* an ETH drop below a round number (so a "price below" rule can fire)
* a SOL rise above a round number (so a "price above" rule can fire)

Put the exact values in the step report so the acceptance tests and the video can use them.

**Sample script values:**

| Coin | Values |
|---|---|
| BTC | high 47000.00 at step 4, low 45900.00 at step 9 (a 2.34% dip). A PERCENT_DROP 1 rule first fires at step 7 (46400.00, 1.28%). |
| ETH | starts 1446.50, first below 1400 at step 10 (1398.40), lowest 1392.10 at step 12, back above 1400 at step 14. |
| SOL | starts 57.80, first above 60 at step 10 (60.15), highest 60.45 at step 11, back below 60 at step 14. |

Acceptance tests and the video use these rules: BTC PERCENT_DROP 1, ETH PRICE_BELOW 1400, SOL PRICE_ABOVE 60. One loop is 20 steps of 3 seconds.

**Fallback (caching):** if a live call fails or times out, return the last good price for that coin, labeled `CACHED`. If there is no cached price yet, log a warning and skip that coin for this poll. Live mode never makes up a price, and never switches to sample data by itself.

**History:** every observation is saved. The window high is the highest price for that coin in the last 60 minutes, including the current price. A scheduled job deletes history older than 24 hours, once an hour.

**Read endpoints:**

* `GET /prices/latest`: latest price per coin with source and time
* `GET /prices/{symbol}/history?minutes=60`: history for one coin

## 5. Events

Records in `common`. JSON on the wire. Times are UTC ISO 8601.

Price updated:

```json
{
  "eventId": "6f1c2a90-...",
  "symbol": "BTC",
  "price": 50085.62,
  "currency": "USD",
  "windowHigh": 50500.00,
  "windowMinutes": 60,
  "source": "LIVE",
  "observedAt": "2026-12-09T16:41:00Z"
}
```

Alert triggered:

```json
{
  "eventId": "a81d4b12-...",
  "alertId": 12,
  "symbol": "BTC",
  "ruleType": "PERCENT_DROP",
  "threshold": 0.5,
  "price": 50000.00,
  "message": "BTC dropped 0.99% from its 60 minute high of $50,500.00. Now $50,000.00.",
  "priceSource": "LIVE",
  "triggeredAt": "2026-12-09T16:41:15Z"
}
```

`source` and `priceSource` are one of `LIVE`, `CACHED`, `SAMPLE`. `ruleType` is one of `PRICE_ABOVE`, `PRICE_BELOW`, `PERCENT_DROP`. Every event gets a new random UUID as `eventId`.

## 6. RabbitMQ topology

| Exchange (topic, durable) | Routing keys | Queue (durable) | Binding | Consumer |
|---|---|---|---|---|
| `crypto.prices` | `price.BTC`, `price.ETH`, `price.SOL` | `alert-service.price-updates` | `price.*` | alert service |
| `crypto.alerts` | `alert.triggered.BTC`, and so on | `notification-service.alert-triggered` | `alert.triggered.*` | notification service |

Dead letters:

* Exchange `crypto.dlx` (direct, durable).
* Each consumer queue has the arguments `x-dead-letter-exchange = crypto.dlx` and `x-dead-letter-routing-key = <queue name>.dlq`.
* Queues `alert-service.price-updates.dlq` and `notification-service.alert-triggered.dlq`, each bound to `crypto.dlx` with its own name as the key.

Who declares what: a publisher declares its exchange. A consumer declares the exchange it reads from, its queue, its binding, the dead letter exchange, and its dead letter queue. Declaring the same thing twice with the same settings is safe in RabbitMQ.

Messages are persistent with content type `application/json`. Consumers use manual acknowledge mode. All names live as constants in `common`.

## 7. Consuming messages (the base consumer)

Every consumer goes through the same four steps:

1. Receive: turn the message bytes into the event record. If the JSON is broken, reject.
2. Validate: check required fields and value rules (for example price above 0, known symbol). If invalid, reject.
3. Handle: the service specific work.
4. Acknowledge: ack on success.

Reject means `basicReject` with requeue false, so RabbitMQ moves the message to the dead letter queue. If the handle step throws, also reject with requeue false and log the error. Never requeue forever.

In version 2 this is an abstract base class in `common` with a final method for the four steps and abstract or hook methods for validate and handle. Both consumers extend it.

Publishing goes through one small event publisher in `common` that turns a record into JSON bytes with Jackson, sets the content type and persistent delivery, and sends it with `RabbitTemplate`. We do our own JSON on both sides, so we do not depend on a version specific message converter class.

## 8. Alert service

**Rules (what a user creates):**

| Type | Fires when |
|---|---|
| `PRICE_ABOVE` | price ≥ threshold |
| `PRICE_BELOW` | price ≤ threshold |
| `PERCENT_DROP` | drop percent ≥ threshold, where drop percent = (windowHigh − price) ÷ windowHigh × 100, rounded to 2 decimals half up |

The threshold for percent drop is a percent, greater than 0 and at most 100. For the price rules it is a dollar amount above 0.

**States:**

| State | Checks prices? | Leaves the state when |
|---|---|---|
| ACTIVE | yes | the rule matches: goes to TRIGGERED and publishes an alert triggered event. The user snoozes it: goes to SNOOZED. |
| TRIGGERED | no | the user re-arms it: goes to ACTIVE. The user snoozes it: goes to SNOOZED. |
| SNOOZED | no | the snooze time passes: goes to ACTIVE, checked when the next price event for that coin arrives. The user re-arms it: goes to ACTIVE. |

Not allowed transitions (for example re-arming an ACTIVE alert) return 409.

Snoozing a rule that is already SNOOZED returns 409. Re-arm and an expired snooze both clear snoozedUntil. Symbols are case insensitive (btc works) and stored in upper case.

**REST API:**

| Method and path | Purpose | Success |
|---|---|---|
| `POST /alerts` body `{ "symbol": "BTC", "type": "PERCENT_DROP", "threshold": 0.5 }` | create a rule in ACTIVE | 201 with the alert |
| `GET /alerts` | list all rules | 200 |
| `GET /alerts/{id}` | one rule | 200 |
| `DELETE /alerts/{id}` | delete a rule | 204 |
| `POST /alerts/{id}/rearm` | TRIGGERED or SNOOZED to ACTIVE | 200 with the alert |
| `POST /alerts/{id}/snooze?minutes=10` | to SNOOZED for 1 to 1440 minutes | 200 with the alert |

Alert response: `id`, `symbol`, `type`, `threshold`, `state`, `createdAt`, `lastTriggeredAt`, `snoozedUntil`.

Errors use Spring's `ProblemDetail`: 400 for bad input (unknown symbol, unknown type, threshold out of range, minutes out of range), 404 for unknown id, 409 for a not allowed transition.

Swagger UI at `/swagger-ui.html`. A `requests.http` file at the repo root has the same calls.

**Evaluating a price event:** load the alerts for that coin that are ACTIVE or SNOOZED. Move expired snoozes to ACTIVE. For each ACTIVE alert, check its rule. On a match, move it to TRIGGERED, set `lastTriggeredAt`, save, and publish an alert triggered event with a plain message:

* above: "SOL rose above $250.00. Now $251.40."
* below: "ETH fell below $3,000.00. Now $2,985.10."
* drop: "BTC dropped 0.99% from its 60 minute high of $50,500.00. Now $50,000.00."

## 9. Notification service

* Consumes alert triggered events.
* Idempotent: `eventId` is a unique column. If an event with the same id was already saved, ack it and do nothing.
* Saves the notification and prints one console line: `[ALERT] <message> (source: LIVE)`.
* `GET /notifications?limit=50`: newest first. Default 50, max 200.
* Live page at `/`: plain HTML, CSS, and JavaScript with no libraries and no CDN or external font URLs, so it works offline. The two fonts ship in `static/fonts/` with their license files. It polls `GET /notifications` every 3 seconds and uses `textContent` for all server text.
* Header: a dark harbor band with the system name, one line saying what the page shows, and a status line that says the page checks every 3 seconds and when it last updated. A small sea glass dot beats once on every good refresh. If the notification service can not be reached, the status line turns into a pale rust chip that says so, and the page keeps trying.
* Each row shows the coin, the message, the time (the exact date and time on hover), and the source label. The coin is a square tile in its own color with the symbol, and the coin's name (Bitcoin, Ethereum, Solana) sits above the message. A coin outside those three gets a plain tile. The labels read Live, Cached, and Sample, and each has its own shape: solid for a fresh Coinbase price, outlined for the last good Coinbase price after a failed call, and dashed for a scripted demo price. A small legend under the header says what each one means.
* A new alert slides in with a lamp outline, a pale lamp wash, and a "New" tag by the time, and its coin tile stamps once. Over 6 seconds the outline, wash, and tag fade. Lamp is used for nothing else. The list is a polite live region after the first load, so screen readers announce new rows. With reduced motion on, nothing moves: the mark shows as it is and goes away after the same 6 seconds.
* A short note says the prices come from the demo script when any shown alert is Sample.
* Empty state: the three coin tiles, faded, then "No alerts yet" and one sentence telling the user to create a rule in the Swagger UI at http://localhost:8082/swagger-ui.html, as a link.
* Footer: plain links to Swagger UI, the latest prices endpoint, and the RabbitMQ management page. The page never calls those services itself.
* Colors: paper `#F5F2EA` (background), harbor `#14303A` (header band and Live label), ink `#1C2A2E` (text), fog `#56656A` (second line text), pencil `#DCD6C8` (lines), sea glass `#8CD3C5` (the refresh dot), lamp `#F2B33D` with wash `#FCEBC4` (new alerts only), rust `#A1452C` (the error only). Coin tiles: BTC copper `#8C3E12` on `#F2D3BB`, ETH cobalt `#1F4A80` on `#CDDCF0`, SOL teal `#0B5C56` on `#C2E5DF`. Every text color passes WCAG AA on its background.
* Fonts: Bricolage Grotesque for the title, coin tiles, and empty state heading, and Public Sans for everything else, with tabular numbers for times. Both are under the SIL Open Font License 1.1.
* Screenshots: `docs/screenshots/empty.png` and `docs/screenshots/alerts.png`.

## 10. Docker Compose

`docker compose up --build` starts:

| Container | Port | Notes |
|---|---|---|
| `rabbitmq` | 5672, 15672 | `rabbitmq:4-management`, health check `rabbitmq-diagnostics -q ping` |
| `price-service` | 8081 | waits for RabbitMQ healthy |
| `alert-service` | 8082 | waits for RabbitMQ healthy |
| `notification-service` | 8083 | waits for RabbitMQ healthy |

* Each service has a two stage Dockerfile. Stage one uses `eclipse-temurin:25-jdk`, copies the parent pom, the `common` module, and its own module, and runs `./mvnw -B -pl <module> -am package -DskipTests`. Stage two uses `eclipse-temurin:25-jre` and runs the jar. The build context is the repo root.
* Named volumes `price-data`, `alert-data`, `notification-data`, one per service, mounted at `/data`.
* A `docker` Spring profile sets the RabbitMQ host to `rabbitmq` and the H2 file under `/data`.
* Each service has an Actuator health endpoint, used by compose health checks.

`docker-compose.demo.yml` is an override file that:

* sets `PRICE_SOURCE=sample` and the poll interval to 3 seconds
* points each service at a separate demo database file (for example `/data/price-demo`), so sample prices and demo rules never mix with live data

Demo command: `docker compose -f docker-compose.yml -f docker-compose.demo.yml up --build`

Other commands: `docker compose down` to stop, `docker compose down -v` to stop and wipe all data.

`.gitattributes` forces LF line endings for `mvnw` and `*.sh`, or the wrapper fails inside Linux containers.

## 11. Design patterns

These seven are counted. Each must be easy to point at in version 2.

| # | Pattern | Where | Why it fits |
|---|---|---|---|
| 1 | Observer | events through RabbitMQ: the price service publishes, the alert service subscribes; the alert service publishes, the notification service subscribes. In code: the event publisher in `common` and the consumers. | publishers do not know who listens, so a new subscriber needs no change to the publisher |
| 2 | Strategy | alert service: one class per rule type behind one rule interface | each rule type has its own check, and a new type is one new class |
| 3 | Factory (simple factory) | alert service: turns the type and threshold from the REST request (or the database) into the right rule object | the rest of the code never switches on rule type. It is a simple factory: one class with one method that picks which rule object to build, not the Factory Method or Abstract Factory pattern from the Gang of Four book. The Javadoc header on that class reads "Pattern: Factory (simple factory)." |
| 4 | Adapter | price service: `CoinbasePriceClient` turns Coinbase's JSON into our own price quote record behind a `PriceClient` interface. The sample client implements the same interface. | the rest of the system never sees Coinbase's shape, and the source can be swapped |
| 5 | Proxy | price service: a caching price client wraps the real client and returns the cached price on failure | adds caching and fallback without changing the client or its callers |
| 6 | Template Method | `common`: the abstract base consumer with the fixed receive, validate, handle, acknowledge steps | both consumers follow the same safe steps and only write their own validate and handle parts |
| 7 | State | alert service: one class per alert state | each state decides what is allowed, which stops repeat firing and replaces if statements |

Backup eighth pattern: Facade. `AlertService` fronts the factory, strategies, states, repository, and event publisher. The REST controller and the price event consumer only call the facade.

Present but not counted (listed in the docs under "Also present, not counted"): Repository, Singleton, and three messaging patterns from *Enterprise Integration Patterns* (Hohpe and Woolf): Publish Subscribe Channel (the distributed form of Observer), Dead Letter Channel (the `.dlq` queues), and Idempotent Receiver (the notification service ignoring duplicate `eventId`s).

## 12. Version 1 and version 2

Version 1 is the first working build. It must be fully correct, run in Docker, and pass every test. It is written as a typical first draft:

* price service: one `PriceService` class does the Coinbase call, reads the JSON with a map or tree, handles the cache with if statements, and reads the sample file
* alert service: one `AlertService` class with a switch on rule type and if statements on the state field
* each consumer has its own full receive, validate, handle, acknowledge code (repeated between the two services)
* `common` holds only the event records, enums, and names

Do not create the pattern classes in version 1. Do not write broken, silly, or fake code on purpose.

Version 2 is the refactor. Same behavior, same REST API, same events, same queues. Each pattern gets its own small classes. `PriceService`, `AlertService`, and `NotificationService` stay in place with the same public methods, and get thinner.

Proof the refactor is safe:

* The `acceptance-tests` module is written in prompt 06 and never edited after the `v1` tag.
* Version 1 unit tests only call public methods of `PriceService`, `AlertService`, and `NotificationService`, which keep their packages and public signatures in version 2. They get those classes from a Spring test context so constructor changes do not break them.
* Version 2 adds unit tests for each pattern class.
* Line counts per main source file at `v1` and `v2` go in `docs/refactoring-summary.md`.
* Git tags `v1` and `v2`.

## 13. Tests

Unit tests (each service module and `common`): no Docker needed. In Spring test contexts, use a `test` profile with in memory H2, listener auto startup turned off, and `RabbitTemplate` replaced with a mock. Tests never call the real Coinbase. Coinbase parsing is tested with a saved real response in test resources and a mock HTTP server. Cover:

* each rule type's check, including exact boundaries
* the rule factory for each type and for bad input
* the Coinbase adapter reading the saved response
* the caching proxy returning the cached price on timeout, and skipping when nothing is cached
* the window high calculation and history cleanup
* every allowed and not allowed state change
* the base consumer acking good messages and rejecting broken JSON, invalid events, and handler failures
* idempotency in the notification service
* REST validation and error codes

Acceptance tests (`acceptance-tests` module): plain JUnit tests that call the running system over HTTP with Java's `HttpClient` and wait with Awaitility. They run only with `./mvnw verify -Pacceptance`, after the demo stack is up. Required cases:

* create a BTC percent drop rule (1 percent), an ETH price below rule, and a SOL price above rule using the sample values, then within 90 seconds all three appear in `GET /notifications`
* each fired rule is now TRIGGERED
* snooze moves a rule to SNOOZED, re-arm moves it to ACTIVE
* deleting a rule returns 204 and then 404
* unknown symbol returns 400, re-arming an ACTIVE rule returns 409
* the RabbitMQ management API (`http://localhost:15672/api/queues`, user guest) shows both consumer queues and both dead letter queues, and each consumer queue has a consumer

Tests clean up the rules they create.

## 14. Docs in the repo

| File | Content |
|---|---|
| `README.md` | what it is, requirements (Docker), run, demo mode, test, ports, links to every doc |
| `docs/context-and-requirements.md` | project context, functional and non functional requirements |
| `docs/use-cases.md` | use cases with IDs, flows, and the acceptance tests that cover them |
| `docs/architecture.md` | service boundaries, communication flow, data responsibilities, why this architecture, why RabbitMQ, what was rejected and why |
| `docs/design-patterns.md` | the pattern table with file paths, how and why each was chosen |
| `docs/refactoring-summary.md` | before, after, benefit for each change, plus line counts |
| `docs/design-decisions.md` | this file |
| `docs/uml/` | `.puml` sources and rendered `.png` files |
| `prompts/` | every prompt used, in order, plus `followups.md` |
| `requests.http` | ready to run REST calls |

Why this architecture (for `docs/architecture.md`): three services split by data ownership, events for loose coupling, RabbitMQ because it is one light container, the management page shows queues live, Spring AMQP is simple, and topic exchanges route by coin. Kafka was not chosen because it is built for very high volume and replay, which this does not need, and it needs more setup and memory. Rejected: an API gateway (one more container and more config, no better boundaries), a separate price history service (splits one responsibility in two), a separate dashboard service (a static page in the notification service is enough), and PostgreSQL per service (three more containers; switching later is a config change because of JPA).

UML set: use case diagram, deployment diagram (containers, ports, volumes, exchanges, queues), message flow sequence diagram (from a Coinbase poll to the page), alert service class diagram for version 1 and for version 2, price service class diagram for version 2, `common` messaging class diagram, alert state diagram.

## 15. Running

* Live: `docker compose up --build`
* Demo: `docker compose -f docker-compose.yml -f docker-compose.demo.yml up --build`
* Pages: notifications http://localhost:8083, Swagger UI http://localhost:8082/swagger-ui.html, RabbitMQ http://localhost:15672 (guest / guest), prices http://localhost:8081/prices/latest
* Unit tests: `./mvnw verify` (PowerShell: `.\mvnw.cmd verify`)
* Acceptance tests: start the demo stack, then `./mvnw verify -Pacceptance`
