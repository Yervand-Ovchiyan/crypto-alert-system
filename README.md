# Crypto alert system

[![CI](https://github.com/Yervand-Ovchiyan/crypto-alert-system/actions/workflows/ci.yml/badge.svg)](https://github.com/Yervand-Ovchiyan/crypto-alert-system/actions/workflows/ci.yml)

Three Spring Boot services that watch crypto prices, check them against your alert rules, and show fired alerts on a live page. They talk through RabbitMQ.

* The price service reads BTC, ETH, and SOL prices from the public Coinbase API every 15 seconds.
* The alert service keeps your rules, for example "tell me when BTC drops 1% from its 60 minute high", and checks every new price against them.
* The notification service saves every alert that fired and shows it on a live page.

The system only reads prices. It never trades, never logs in to an exchange, and needs no API key.

![Live alerts page with three alerts](docs/screenshots/alerts.png)

## Requirements

* Docker Desktop

To run the unit tests outside Docker you also need a JDK 21 or newer. The Maven wrapper downloads Maven for you.

## Run

Live mode uses real prices from Coinbase. The same command works in Git Bash and PowerShell.

The stack keeps running in this window and prints its logs here. Open a second window for the commands further down, or add `-d` to run the stack in the background.

```
docker compose up --build
```

## Demo mode

Demo mode uses a scripted list of sample prices every 3 seconds, so alerts fire within about a minute. It keeps its own database files, so demo data never mixes with live data.

```
docker compose -f docker-compose.yml -f docker-compose.demo.yml up --build
```

To see alerts fire, create these three rules in Swagger UI or with [`requests.http`](requests.http):

* BTC, `PERCENT_DROP`, threshold 1
* ETH, `PRICE_BELOW`, threshold 1400
* SOL, `PRICE_ABOVE`, threshold 60

## Stop

Stop the containers and keep the data:

```
docker compose down
```

Stop the containers and wipe all data:

```
docker compose down -v
```

## Pages

| Page | URL |
|---|---|
| Live alerts page | http://localhost:8083 |
| Swagger UI for alert rules | http://localhost:8082/swagger-ui.html |
| RabbitMQ management (guest / guest) | http://localhost:15672 |
| Latest prices | http://localhost:8081/prices/latest |

After a rebuild, press Ctrl+F5 on the live alerts page once, or the browser may show the old version.

## Tests

Unit tests, no Docker needed. They never call the real Coinbase API.

```
./mvnw verify
```

PowerShell:

```
.\mvnw.cmd verify
```

Acceptance tests run against the real system. Start the demo stack first, then run:

```
./mvnw verify -Pacceptance
```

PowerShell:

```
.\mvnw.cmd verify -Pacceptance
```

GitHub Actions runs the unit tests on every push.

## How to see the message flow

1. Start the demo stack and open RabbitMQ management at http://localhost:15672 (user `guest`, password `guest`).
2. Open the Exchanges tab. `crypto.prices` and `crypto.alerts` are the two topic exchanges. `crypto.dlx` is the dead letter exchange.
3. Open the Queues tab. `alert-service.price-updates` gets a message about every second, one per coin every 3 seconds. Each consumer queue shows 1 consumer, and its ready count stays at 0 because the service acks each message right away.
4. Create the three demo rules. When one fires, `notification-service.alert-triggered` shows a small spike in its message rate, and the alert shows up on the live page within 3 seconds.
5. To see dead lettering, open `crypto.prices` on the Exchanges tab, publish a message with routing key `price.BTC` and the payload `not json`, then open the Queues tab. The message is in `alert-service.price-updates.dlq`.

The [architecture doc](docs/architecture.md) walks through the same flow step by step.

## Docs

* [Context and requirements](docs/context-and-requirements.md)
* [Use cases](docs/use-cases.md)
* [Architecture](docs/architecture.md): service boundaries, communication flow, data responsibilities, failure handling, and why RabbitMQ
* [Design patterns](docs/design-patterns.md)
* [Refactoring summary](docs/refactoring-summary.md): version 1 compared with version 2
* [Design decisions](docs/design-decisions.md)
* [UML diagrams](docs/uml/): PlantUML sources and rendered images
* [Screenshots](docs/screenshots/)
* [requests.http](requests.http): ready to run REST calls
* [Prompts](prompts/): every prompt used to build this, in order, and [how the prompts were made](prompts/README.md)
