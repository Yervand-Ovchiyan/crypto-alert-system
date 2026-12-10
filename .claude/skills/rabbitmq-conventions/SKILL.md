---
name: rabbitmq-conventions
description: How this repo uses RabbitMQ with Spring AMQP: exchange and queue names, declarations, dead letter setup, JSON publishing, manual acknowledge consumers, test setup, and how to check the broker. Use for any code or config that publishes or consumes messages, and for any messaging test.
---

# RabbitMQ conventions

The full topology is in `docs/design-decisions.md` sections 5, 6, and 7. This skill says how to build it.

## Names

All exchange, queue, and routing key names are constants in one class in `common` (for example `MessagingNames`). Never type a name as a string literal anywhere else. Routing keys for one coin are built with a small helper: `price.` + symbol, `alert.triggered.` + symbol.

## Declarations

Use Spring AMQP `Declarables` beans in each service's config class.

* Publisher side: declare the topic exchange it publishes to.
* Consumer side: declare the exchange it reads from, the dead letter exchange `crypto.dlx`, its queue with the two dead letter arguments, its dead letter queue, and both bindings.

Queue arguments:

```
x-dead-letter-exchange    = crypto.dlx
x-dead-letter-routing-key = <queue name>.dlq
```

If you change a queue's arguments after it exists in a running broker, RabbitMQ refuses the new declaration. During development, run `docker compose down -v` to clear the broker and the volumes, then start again.

## Publishing

One event publisher in `common`:

1. Turn the record into JSON bytes with a Jackson 3 `JsonMapper` (see `spring-boot-4-notes`). Write times as ISO 8601 strings, not numbers.
2. Build a `Message` with content type `application/json` and persistent delivery mode.
3. Send with `RabbitTemplate.send(exchange, routingKey, message)`.

We do our own JSON, so do not configure a message converter class.

## Consuming

* Set `spring.rabbitmq.listener.simple.acknowledge-mode: manual`.
* Listener methods take the raw `Message` and the `Channel` so the code can ack or reject.
* Ack with `channel.basicAck(deliveryTag, false)`.
* Reject with `channel.basicReject(deliveryTag, false)`. The `false` means do not requeue, so the message goes to the dead letter queue.
* Log every reject with the reason and the event id if it could be read.
* Set prefetch to a small number such as 10.

## Tests

* Unit tests do not start a broker. In Spring test contexts use a `test` profile with `spring.rabbitmq.listener.simple.auto-startup: false` and replace `RabbitTemplate` with `@MockitoBean`.
* To test a consumer, call its listener method directly with a built `Message` and a mocked `Channel`, then verify `basicAck` or `basicReject` was called with the right arguments.
* To test publishing, capture the `Message` sent to the mocked `RabbitTemplate` and check the exchange, routing key, content type, and JSON body.
* End to end checks with the real broker belong in the `acceptance-tests` module only.

## Checking the running broker

* Management page: http://localhost:15672, user `guest`, password `guest`.
* The Exchanges tab shows `crypto.prices`, `crypto.alerts`, `crypto.dlx`.
* The Queues tab shows both consumer queues and both `.dlq` queues, with message rates.
* The HTTP API at `http://localhost:15672/api/queues` returns the same data as JSON (basic auth guest / guest).
* To prove dead lettering works, publish a broken message from the management page to `crypto.prices` with routing key `price.BTC` and watch it land in `alert-service.price-updates.dlq`.
