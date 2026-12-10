# Prompt 05: version 1 notification service and live page

## Goal

Build the first working notification service: consume alert events without duplicates, save them, print them, serve the list endpoint, and serve the live page. Version 1 rules apply.

## Read first

* `CLAUDE.md`
* `docs/design-decisions.md` sections 5, 6, 7, 9, 12
* Skills `pattern-refactor` (version 1 part) and `rabbitmq-conventions`

## Tasks

1. Notification entity with a unique `eventId` column, and its repository.
2. Version 1 style: one `NotificationService` with public methods `record(AlertTriggeredEvent)` and `recent(limit)`. `record` skips events whose `eventId` is already saved.
3. The alert event consumer with manual acknowledge, its own receive, validate, handle, acknowledge code written out in full (version 1 style, like the alert service consumer).
4. `GET /notifications?limit=50` from section 9.
5. The live page at `/` from section 9: polls every 3 seconds, shows coin, message, time, and source label, has the empty state with the Swagger link. Plain HTML, CSS, and JavaScript. Clean and readable on a laptop screen and in a screen recording.

## Done when

* `./mvnw verify` passes.
* Demo stack running: create one rule of each type using the sample values from prompt 03. Within about a minute, all three alerts show on http://localhost:8083 with the `SAMPLE` label, and each prints one `[ALERT]` line in the notification service log.
* Publishing the same alert message twice from the management page creates only one notification.
* Publishing a broken message to `crypto.alerts` ends up in `notification-service.alert-triggered.dlq`.
* Stack stopped after checking.
* "Notes for Ero" walks one price from the Coinbase call to the row on the page in six or seven short steps.

## Stop

Print the step report and follow the commit protocol in `CLAUDE.md`.
