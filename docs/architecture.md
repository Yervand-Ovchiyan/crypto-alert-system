# Architecture

The crypto alert system is three Spring Boot services and one RabbitMQ broker, started together with Docker Compose. The price service reads prices, the alert service checks them against the user's rules, and the notification service shows the alerts that fired. The services never call each other. They only send events through RabbitMQ.

The deployment diagram below shows the four containers, their ports and volumes, and the exchanges and queues inside RabbitMQ.

![Deployment diagram](uml/deployment.png)

## Service boundaries

Each service owns one part of the problem and the data that goes with it.

| Service | Owns (its own database) | Publishes | Consumes | HTTP |
|---|---|---|---|---|
| price service (8081) | latest prices, 24 hours of price history | price updated events | nothing | read only price endpoints |
| alert service (8082) | alert rules and their state | alert triggered events | price updated events | the REST API for rules, Swagger UI |
| notification service (8083) | notification history | nothing | alert triggered events | notification list, the live page |

The `common` module is a plain library, not a service. It holds the event records, the shared enums, the exchange and queue names, the base consumer, and the event publisher. It has no business logic and no database code, so it can not become a back door between the services.

How I drew the lines:

* A boundary goes where the data changes owner. Prices come from outside and are facts. Rules are things the user makes and changes. Notifications are a record of what already happened. Each of those has its own lifetime, so each gets its own service and database.
* Each service has one reason to change. A new price source only touches the price service. A new rule type only touches the alert service. A new way to show alerts (an email, for example) only touches the notification service.
* The browser page only calls the notification service it was loaded from. It never asks the alert service or the price service for data.

## Communication flow

The sequence diagram below follows one BTC price poll in live mode, from the scheduler to the live page. The numbers in the list match the numbers on the arrows.

![Message flow sequence diagram](uml/sequence-message-flow.png)

1. `PriceScheduler` calls `PriceService.pollOnce()` every 15 seconds (every 3 seconds in demo mode). The poll does the steps below once for each coin: BTC, ETH, and SOL.
2. `PriceService` asks its `PriceClient` for a quote. The client it gets is `CachingPriceClient`.
3. `CachingPriceClient` passes the call to the real client, `CoinbasePriceClient`.
4. `CoinbasePriceClient` calls `GET https://api.coinbase.com/v2/prices/BTC-USD/spot` with a 3 second timeout.
5. Coinbase answers with JSON. The client reads the amount string into a `BigDecimal` and returns a `PriceQuote` labeled `LIVE`. `CachingPriceClient` keeps it as the last good quote for BTC.
6. `PriceService` gets the quote.
7. `PriceService` saves a `PriceObservation`, works out the 60 minute high from its own history, and publishes a `PriceUpdatedEvent`:
   * exchange `crypto.prices` (topic)
   * routing key `price.BTC`
8. RabbitMQ routes the message to every queue bound with a matching pattern. The only one is `alert-service.price-updates`, bound with `price.*`.
9. RabbitMQ delivers the message to `PriceUpdateListener` in the alert service. Its `onMessage` method calls the base consumer's `consume`, which reads the JSON into the record and validates it.
10. The listener's handle step calls `AlertService.evaluate(event)`.
11. `AlertService` loads the BTC alerts that are ACTIVE or SNOOZED, ends any snooze that is over, and for each alert that checks prices, gets a rule object from `AlertRuleFactory` and calls `check(event)`.
12. The rule matches and returns the message text, for example "BTC dropped 1.28% from its 60 minute high of $47,000.00. Now $46,400.00."
13. `AlertService` moves the alert to TRIGGERED and publishes an `AlertTriggeredEvent`:
    * exchange `crypto.alerts` (topic)
    * routing key `alert.triggered.BTC`
14. The handle step finished without an error, so the listener acks the price message and RabbitMQ removes it from `alert-service.price-updates`.
15. RabbitMQ routes the alert message to `notification-service.alert-triggered`, bound with `alert.triggered.*`.
16. RabbitMQ delivers it to `AlertTriggeredListener` in the notification service, which runs the same receive and validate steps.
17. The handle step calls `NotificationService.record(event)`, which saves the notification once per `eventId`.
18. The listener acks the message.
19. The live page calls `GET /notifications?limit=50` on `NotificationController` every 3 seconds.
20. The answer lists the notifications, newest first. The page adds the new row and marks it with a lamp outline and a "New" tag for 6 seconds.

Every message is JSON, persistent, with content type `application/json`. Both consumer queues are durable and use manual acks with a prefetch of 10.

The routing keys end in the coin symbol on purpose. Today each queue takes every coin with `*`. A future consumer that only cares about BTC could bind with `price.BTC` and get only those events, and the publisher would not change.

## Data responsibilities

Each service has its own H2 database file on its own Docker volume.

| Service | Volume | Table | What it holds | How long |
|---|---|---|---|---|
| price service | `price-data` | `price_observation` | symbol, price, source (`LIVE`, `CACHED`, or `SAMPLE`), time | 24 hours. A job deletes older rows once an hour. |
| alert service | `alert-data` | `alert` | symbol, rule type, threshold, state, created time, last triggered time, snoozed until | until the user deletes the rule |
| notification service | `notification-data` | `notification` | event id (unique), alert id, symbol, rule type, threshold, price, message, price source, triggered and received times | kept. The page shows the newest 50. |

Demo mode uses the same volumes but different file names (for example `/data/alert-demo`), so demo rules and sample prices never mix with live data.

Why no service reads another service's database:

* Each service can change its own tables without breaking the others. The only contract between services is the two event records in `common`.
* Each event carries everything the next service needs. The price event has the 60 minute high, so the alert service never has to look at price history. The alert event has the message text, the price, and the source, so the notification service never has to look up the rule.
* A service can be down without breaking the others. If the alert service stops, the price service keeps polling and the price events wait in the durable queue until it comes back.

The cost is that some data is copied. The notification table keeps the symbol, threshold, and rule type from the alert. That is fine here, because a notification is a record of what was true when the alert fired. If the user deletes the rule later, the notification still makes sense.

## Failure handling

**Coinbase fails or is slow.** `CachingPriceClient` catches the failure and returns the last good price for that coin, labeled `CACHED`. The live page shows the Cached label on any alert that came from it. If there is no cached price yet, the price service logs a warning and skips that coin for this poll. Live mode never makes up a price and never switches to sample data by itself.

**A broken or invalid message.** The base consumer rejects it with requeue set to false. The queue's dead letter settings send it to `crypto.dlx`, which routes it to the matching `.dlq` queue: `alert-service.price-updates.dlq` or `notification-service.alert-triggered.dlq`. The same happens if the handle step throws. The message is logged and kept for a person to look at, and it never loops back into the queue.

**The same event arrives twice.** RabbitMQ delivers at least once, so a message can come again, for example after a restart before the ack. Both consumers are safe with that:

* In the notification service, `eventId` has a unique key. `record` skips an event it already saved and still acks it. If two copies arrive at the same moment, the database refuses the second insert and the service treats it as a duplicate.
* In the alert service, an alert that fired is TRIGGERED, and a TRIGGERED alert does not check prices. A second copy of the same price event finds nothing to fire.

**A service or the broker restarts.** Queues and messages are durable and persistent, so events wait in RabbitMQ until the consumer is back. Each service waits in Docker Compose until RabbitMQ is healthy before it starts. The live page shows a clear error when it can not reach the notification service and keeps trying every 3 seconds.

## Why this architecture

* **Three services split by data ownership.** Each one owns the data it creates, as the boundaries section explains. Three is the smallest split where each service has a clear job. Fewer would mix rules with prices. More would split one job in two.
* **Events instead of REST calls between services.** The price service does not know the alert service exists. It publishes a fact and moves on. If the alert service is down, the price service keeps working. This is the Observer pattern across services, and it is why adding a new subscriber needs no change to the publisher.
* **One small shared library.** `common` keeps the event shapes and the queue names in one place, so both sides of a queue always agree on them.

## Why RabbitMQ

* It is one light container (`rabbitmq:4-management`) that starts in a few seconds on a laptop.
* The management page at http://localhost:15672 shows the exchanges, queues, and message rates live. That makes the message flow easy to see and to show in a video.
* Spring AMQP is simple to use: a `RabbitTemplate` to send and a `@RabbitListener` to receive.
* Topic exchanges route by coin through the routing key, which fits the events here.
* Dead letter exchanges are built in, so broken messages have a safe place to go.

Kafka was not chosen. It is built for very high volume and for replaying old events, and this system needs neither. It also needs more setup and more memory, which is a cost on a student laptop with no gain here.

## What was rejected and why

| Option | Why not |
|---|---|
| Kafka | built for very high volume and replay, which this does not need. More setup and memory. |
| An API gateway | one more container and more config, with no better boundaries. Each service already has one port and one job. |
| A separate price history service | it would split one job in two. The price service already reads prices and keeps the history the 60 minute high needs. |
| A separate dashboard service | a static page served by the notification service is enough. It only needs the notifications that service already has. |
| PostgreSQL per service | three more containers. Each service uses JPA, so moving from H2 to PostgreSQL later is a config change, not a code change. |
