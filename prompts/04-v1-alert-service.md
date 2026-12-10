# Prompt 04: version 1 alert service

## Goal

Build the first working alert service: the REST API for rules, Swagger UI, consuming price events, checking rules, the alert states, and publishing alert events. Version 1 rules apply.

## Read first

* `CLAUDE.md`
* `docs/design-decisions.md` sections 5 to 8, 12
* Skills `pattern-refactor` (version 1 part), `rabbitmq-conventions`, `spring-boot-4-notes`

## Tasks

1. Check that a springdoc version supports Spring Boot 4.1. If none does, stop and ask before going on.
2. Alert entity and repository: symbol, type, threshold, state, created at, last triggered at, snoozed until.
3. Version 1 style: one `AlertService` class with public methods `createAlert`, `listAlerts`, `getAlert`, `deleteAlert`, `snooze`, `rearm`, and `evaluate(PriceUpdatedEvent)`. Rule checks are a switch on type. State rules are if statements on the state field. It builds the alert message text and publishes the alert triggered event with the shared publisher.
4. `AlertController` with the six endpoints from section 8, request and response records, validation, and `ProblemDetail` errors (400, 404, 409).
5. The price event consumer with manual acknowledge: its own receive, validate, handle, acknowledge code written out in full (version 1 style), rejecting broken or invalid messages without requeue.
6. Swagger UI at `/swagger-ui.html`.
7. `requests.http` at the repo root with every call, using port 8082.
8. Use an injected `Clock` for all times.

## Done when

* `./mvnw verify` passes.
* Demo stack running: create a percent drop rule for BTC at 1 percent through Swagger UI. Within about a minute it moves to TRIGGERED, and an alert triggered message is published to `crypto.alerts` (check with a temporary queue bound to `alert.triggered.*`, then delete it). Paste the message JSON in the step report.
* Snooze and re-arm work through Swagger UI, and re-arming an ACTIVE rule returns 409.
* Publishing `{"broken": true}` to `crypto.prices` with key `price.BTC` from the management page ends up in `alert-service.price-updates.dlq`.
* Stack stopped after checking.

## Stop

Print the step report and follow the commit protocol in `CLAUDE.md`.
