# Crypto alert system

Three Spring Boot services that watch crypto prices, check them against your alert rules, and show fired alerts on a live page. They talk through RabbitMQ.

## Requirements

* Docker Desktop

To run the unit tests outside Docker you also need a JDK 21 or newer. The Maven wrapper downloads Maven for you.

## Run

Live mode uses real prices from Coinbase.

```
docker compose up --build
```

## Demo mode

Demo mode uses a scripted list of sample prices every 3 seconds, so alerts fire quickly. It keeps its own database files, so demo data never mixes with live data.

```
docker compose -f docker-compose.yml -f docker-compose.demo.yml up --build
```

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
| Notifications | http://localhost:8083 |
| Swagger UI for alert rules | http://localhost:8082/swagger-ui.html |
| RabbitMQ management (guest / guest) | http://localhost:15672 |
| Latest prices | http://localhost:8081/prices/latest |

## Tests

Unit tests, no Docker needed:

```
./mvnw verify
```

PowerShell:

```
.\mvnw.cmd verify
```

Acceptance tests need the demo stack running first:

```
./mvnw verify -Pacceptance
```

PowerShell:

```
.\mvnw.cmd verify -Pacceptance
```

## Docs

Coming soon.
