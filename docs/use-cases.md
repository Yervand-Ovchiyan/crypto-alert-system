# Use cases

The diagram below shows who starts each use case and which service handles it. RabbitMQ is shown as an actor because it delivers events to the consumer services. UC10 happens in both consumer services.

![Use case diagram](uml/use-cases.png)

Requirement IDs (FR and NFR) refer to [context-and-requirements.md](context-and-requirements.md). Acceptance tests are in the `acceptance-tests` module and run against the demo stack with `./mvnw verify -Pacceptance`. Unit tests are in each service module and run with `./mvnw verify`.

## Actors

| Actor | Who or what it is |
|---|---|
| User | a person using Swagger UI, the REST API, the live page, or Docker Compose |
| Scheduler | the timer inside the price service that starts each poll |
| Coinbase API | the public price API the price service reads in live mode |
| RabbitMQ | the broker that delivers events to the alert service and the notification service |

## UC1 Create an alert rule

**Actor:** User

**Preconditions:** The alert service is running.

**Main flow:**

1. The user sends `POST /alerts` with a coin, a rule type, and a threshold, for example `{ "symbol": "BTC", "type": "PERCENT_DROP", "threshold": 0.5 }`. Swagger UI or `requests.http` can send it.
2. The alert service checks the input.
3. The alert service saves the rule in the ACTIVE state.
4. The alert service returns 201 with the new rule, including its id.

**Alternate flows:**

* 2a. The coin is not BTC, ETH, or SOL, the type is unknown, or the threshold is out of range. The alert service returns 400 with a `ProblemDetail` body and saves nothing. The threshold must be above 0 for price rules, and above 0 and at most 100 for a percent drop.

**Postconditions:** A new ACTIVE rule exists and is checked against the next price event for its coin.

**Requirements covered:** FR7, FR12, FR15

**Acceptance tests:** `RuleLifecycleTest.createdRuleIsActiveAndShowsInTheList`, `RuleLifecycleTest.unknownSymbolReturns400Problem`

**Unit tests:** `AlertServiceTest.CreatingAndReading` (`newRuleStartsActive`, `symbolAndTypeAreCaseInsensitiveAndStoredUpperCase`), `AlertServiceTest.RejectingBadInput` (all 11 tests), `AlertControllerTest.createReturns201WithTheActiveRuleAndLocation`, `AlertControllerTest.createWithUnknownSymbolReturns400Problem`, `AlertControllerTest.createWithUnknownTypeReturns400Problem`, `AlertControllerTest.createWithThresholdOutOfRangeReturns400Problem`, `AlertControllerTest.createWithBrokenJsonReturns400Problem`

## UC2 List and view rules

**Actor:** User

**Preconditions:** The alert service is running.

**Main flow:**

1. The user sends `GET /alerts`.
2. The alert service returns 200 with every rule: id, coin, type, threshold, state, created time, last triggered time, and snoozed until time.
3. The user sends `GET /alerts/{id}` for one rule.
4. The alert service returns 200 with that rule.

**Alternate flows:**

* 1a. There are no rules. The alert service returns 200 with an empty list.
* 3a. No rule has that id. The alert service returns 404 with a `ProblemDetail` body.

**Postconditions:** Nothing changes.

**Requirements covered:** FR8, FR12

**Acceptance tests:** `RuleLifecycleTest.createdRuleIsActiveAndShowsInTheList`

**Unit tests:** `AlertServiceTest.CreatingAndReading` (`listReturnsEveryRule`, `getReturnsTheSavedRule`, `unknownIdIsNotFound`), `AlertControllerTest.listReturns200WithEveryRule`, `AlertControllerTest.getReturns200WithTheRule`, `AlertControllerTest.getUnknownIdReturns404Problem`

## UC3 Delete a rule

**Actor:** User

**Preconditions:** A rule with the given id exists.

**Main flow:**

1. The user sends `DELETE /alerts/{id}`.
2. The alert service deletes the rule.
3. The alert service returns 204.

**Alternate flows:**

* 1a. No rule has that id. The alert service returns 404.
* 3a. The user sends `GET /alerts/{id}` for the deleted rule. The alert service returns 404.

**Postconditions:** The rule is gone and never fires again. Notifications it already caused stay in the notification service.

**Requirements covered:** FR9, FR12

**Acceptance tests:** `RuleLifecycleTest.deleteReturns204AndThenTheRuleIs404`

**Unit tests:** `AlertServiceTest.CreatingAndReading` (`deletedRuleIsGone`, `deletingUnknownIdIsNotFound`), `AlertControllerTest.deleteReturns204ThenGetReturns404`, `AlertControllerTest.deleteUnknownIdReturns404Problem`

## UC4 Snooze or re-arm a rule

**Actor:** User

**Preconditions:** A rule with the given id exists.

**Main flow (snooze):**

1. The user sends `POST /alerts/{id}/snooze?minutes=10`.
2. The alert service moves the rule from ACTIVE or TRIGGERED to SNOOZED and sets the snoozed until time.
3. The alert service returns 200 with the rule.
4. The snooze time passes. When the next price event for that coin arrives, the alert service moves the rule back to ACTIVE and checks it.

**Main flow (re-arm):**

1. The user sends `POST /alerts/{id}/rearm`.
2. The alert service moves the rule from TRIGGERED or SNOOZED to ACTIVE.
3. The alert service returns 200 with the rule.

**Alternate flows:**

* Snooze 1a. The minutes are below 1 or above 1440. The alert service returns 400.
* Re-arm 1a. The rule is already ACTIVE. The alert service returns 409 and the rule does not change.
* 1b. No rule has that id. The alert service returns 404.

**Postconditions:** A snoozed rule is not checked until its snooze time passes. A re-armed rule is checked against the next price event for its coin.

**Requirements covered:** FR10, FR11, FR12, FR14

**Acceptance tests:** `RuleLifecycleTest.snoozeMovesRuleToSnoozedAndRearmMovesItBackToActive`, `RuleLifecycleTest.rearmingAnActiveRuleReturns409Problem`

**Unit tests:** `AlertServiceTest.Snoozing` (all 8 tests), `AlertServiceTest.Rearming` (all 3 tests), `AlertServiceTest.Evaluating.triggeredRuleDoesNotFireAgain`, `AlertControllerTest` snooze and re-arm tests (`snoozeReturns200WithSnoozedRule`, `snoozeWithMinutesOutOfRangeReturns400Problem`, `snoozeWithoutMinutesReturns400Problem`, `snoozeUnknownIdReturns404Problem`, `snoozeSnoozedRuleReturns409Problem`, `rearmSnoozedRuleReturns200WithActiveRule`, `rearmActiveRuleReturns409Problem`, `rearmUnknownIdReturns404Problem`)

## UC5 Receive price updates

**Actor:** Scheduler (secondary actor: Coinbase API)

**Preconditions:** The price service and RabbitMQ are running. The service is in live mode.

**Main flow:**

1. Every 15 seconds the scheduler starts a poll.
2. For each coin (BTC, ETH, SOL), the price service calls the Coinbase spot price API with a 3 second timeout.
3. The price service reads the amount as a `BigDecimal` and saves the price.
4. The price service works out the window high: the highest price for that coin in the last 60 minutes, including this one.
5. The price service publishes a price updated event labeled `LIVE` to `crypto.prices` with routing key `price.<coin>`.
6. Once an hour, the price service deletes saved prices older than 24 hours.

**Alternate flows:**

* 2a. The call fails or times out and the price service has a last good price for that coin. It publishes that price labeled `CACHED`.
* 2b. The call fails or times out and there is no cached price yet. The price service logs a warning and skips that coin for this poll. It never makes up a price.

**Postconditions:** One price updated event per coin is in RabbitMQ for the alert service. The price history is up to date.

**Requirements covered:** FR1, FR2, FR3, FR4, NFR4, NFR7

**Acceptance tests:** `PricesTest.latestPricesAreSampleLabeledForAllThreeCoins`, `AlertsFireTest.threeSampleRulesAllFireAndShowUpAsNotificationsWithin90Seconds`

**Unit tests:** `PriceServiceCoinbaseTest` (`pollReadsCoinbaseAmountsExactlyAndPublishesLivePrices`, `pollPublishesEachCoinWithItsOwnRoutingKey`, `serverErrorAfterGoodPollPublishesCachedPrice`, `timeoutAfterGoodPollPublishesCachedPrice`, `failureWithNothingCachedSkipsEveryCoin`, `responseWithoutAmountCountsAsFailure`, `liveModeNeverSwitchesToSampleWhenCoinbaseFails`), `PriceServiceSampleTest` window high and cleanup tests (`windowHighIncludesTheCurrentPrice`, `windowHighIsTheHighestPriceInTheLast60Minutes`, `windowHighStillCountsAPriceExactly60MinutesOld`, `windowHighDropsPricesOlderThan60Minutes`, `cleanupKeepsPricesExactly24HoursOld`, `cleanupDeletesOnlyPricesOlderThan24Hours`), `EventPublisherTest` (all 4 tests)

## UC6 Trigger an alert

**Actor:** RabbitMQ (delivers a price updated event to the alert service)

**Preconditions:** The alert service is running and has rules for the event's coin.

**Main flow:**

1. RabbitMQ delivers a price updated event from the `alert-service.price-updates` queue.
2. The alert service loads the ACTIVE and SNOOZED rules for that coin.
3. The alert service moves any rule whose snooze time has passed back to ACTIVE.
4. For each ACTIVE rule, the alert service checks the rule against the price and the window high.
5. A rule matches. The alert service moves it to TRIGGERED, sets the last triggered time, and saves it.
6. The alert service publishes an alert triggered event to `crypto.alerts` with routing key `alert.triggered.<coin>`. The event has a plain message, for example "SOL rose above $250.00. Now $251.40.", and the price source label.
7. The alert service acknowledges the price event.

**Alternate flows:**

* 1a. The event is broken or invalid. See UC10.
* 4a. No rule matches. Nothing is published, and the alert service acknowledges the event.
* 4b. A rule is TRIGGERED. It is not checked, so it does not fire again until a user re-arms it.

**Postconditions:** Every matching rule is TRIGGERED, and one alert triggered event per matching rule is in RabbitMQ for the notification service.

**Requirements covered:** FR13, FR14, NFR3, NFR6

**Acceptance tests:** `AlertsFireTest.eachFiredRuleIsNowTriggered`, `AlertsFireTest.threeSampleRulesAllFireAndShowUpAsNotificationsWithin90Seconds`

**Unit tests:** `AlertServiceTest.PriceAboveRule`, `AlertServiceTest.PriceBelowRule`, `AlertServiceTest.PercentDropRule`, `AlertServiceTest.Evaluating` (all tests in each), `PriceUpdateListenerTest.validEventIsHandledThenAcked`

## UC7 Record a notification

**Actor:** RabbitMQ (delivers an alert triggered event to the notification service)

**Preconditions:** The notification service is running.

**Main flow:**

1. RabbitMQ delivers an alert triggered event from the `notification-service.alert-triggered` queue.
2. The notification service checks that no notification with this `eventId` is saved yet.
3. The notification service saves the notification.
4. The notification service prints one console line, for example `[ALERT] BTC dropped 0.99% from its 60 minute high of $50,500.00. Now $50,000.00. (source: LIVE)`.
5. The notification service acknowledges the event.

**Alternate flows:**

* 1a. The event is broken or invalid. See UC10.
* 2a. A notification with this `eventId` is already saved, for example because RabbitMQ delivered the event twice. The notification service acknowledges the event and does nothing else.

**Postconditions:** The notification is saved once and shows up in `GET /notifications`.

**Requirements covered:** FR16, FR17, NFR2, NFR6

**Acceptance tests:** `AlertsFireTest.threeSampleRulesAllFireAndShowUpAsNotificationsWithin90Seconds`

**Unit tests:** `NotificationServiceTest.recordSavesEveryFieldOfTheEvent`, `NotificationServiceTest.sameEventIdIsSavedOnlyOnce`, `NotificationServiceTest.differentEventsForTheSameAlertAreBothSaved`, `AlertTriggeredListenerTest.validEventIsRecordedThenAcked`, `AlertTriggeredListenerTest.duplicateEventIsStillAcked`

## UC8 View live notifications

**Actor:** User

**Preconditions:** The notification service is running.

**Main flow:**

1. The user opens http://localhost:8083.
2. The page calls `GET /notifications` every 3 seconds.
3. The notification service returns the newest 50 notifications, newest first.
4. The page shows each one with its coin, message, time, and a Live, Cached, or Sample source label. A legend under the header says what each label means.

**Alternate flows:**

* 2a. A client calls `GET /notifications?limit=N` directly. The service returns at most N notifications, and never more than 200.
* 3a. There are no notifications yet. The page tells the user to create a rule in Swagger UI and links to http://localhost:8082/swagger-ui.html.

**Postconditions:** Nothing changes. The user sees new alerts within about 3 seconds of them being saved.

**Requirements covered:** FR18, FR19, NFR6

**Acceptance tests:** `AlertsFireTest.threeSampleRulesAllFireAndShowUpAsNotificationsWithin90Seconds`

**Unit tests:** `NotificationServiceTest.recentIsNewestFirst`, `NotificationServiceTest.recentReturnsAtMostLimit`, `NotificationServiceTest.limitBelowOneUsesTheDefaultOf50`, `NotificationServiceTest.limitAbove200IsCutTo200`, `NotificationServiceTest.recentIsEmptyWhenNothingWasSaved`, `NotificationControllerTest.listReturnsNewestFirstWithTheSourceLabel`, `NotificationControllerTest.limitParameterCapsTheList`

## UC9 Run in demo mode

**Actor:** User

**Preconditions:** Docker Desktop is running. No internet connection is needed once the images are built.

**Main flow:**

1. The user runs `docker compose -f docker-compose.yml -f docker-compose.demo.yml up --build`.
2. All four containers start, and the services use their own demo database files.
3. Every 3 seconds, the price service reads the next price for each coin from `sample-prices.json` and publishes it labeled `SAMPLE`.
4. The user creates rules that match the sample values (UC1). Within one loop of about 60 seconds, the BTC dip, the ETH drop, and the SOL rise fire those rules (UC6).
5. The fired alerts show up on the live page with the Sample label, and a note says the prices come from the demo script (UC8).

**Alternate flows:**

* 3a. The sample file reaches its end. The price service starts again at the first step.

**Postconditions:** Demo rules and notifications are in the demo database files, apart from live data.

**Requirements covered:** FR6, NFR1, NFR5, NFR6

**Acceptance tests:** `PricesTest.latestPricesAreSampleLabeledForAllThreeCoins`, `AlertsFireTest.threeSampleRulesAllFireAndShowUpAsNotificationsWithin90Seconds`, `HealthEndpointsTest.serviceHealthIsUp`

**Unit tests:** `PriceServiceSampleTest.firstPollPublishesStepOneOfTheScriptLabeledSample`, `PriceServiceSampleTest.scriptHasTheBtcDipEthDropAndSolRiseUsedByTheDemo`, `PriceServiceSampleTest.scriptStartsOverAfterTheLastStep`

## UC10 Handle a broken message

**Actor:** RabbitMQ (delivers a message to the alert service or the notification service)

**Preconditions:** A consumer service is running.

**Main flow:**

1. RabbitMQ delivers a message whose body is not valid JSON for the expected event.
2. The consumer cannot read the event and logs the reason.
3. The consumer rejects the message without requeue.
4. RabbitMQ moves the message to the queue's dead letter queue through `crypto.dlx`, for example to `alert-service.price-updates.dlq`.

**Alternate flows:**

* 1a. The JSON is valid but a field breaks a rule, for example a price of 0 or an unknown coin. The consumer logs the reason and rejects the message as in step 3.
* 1b. The event is valid but handling it throws an error. The consumer logs the error and rejects the message as in step 3.

**Postconditions:** The bad message is in the dead letter queue where it can be inspected on the RabbitMQ management page. It is never requeued forever, and the next messages keep flowing.

**Requirements covered:** FR20, NFR3

**Acceptance tests:** `BrokerTest.brokenPriceMessageEndsUpInTheDeadLetterQueue`, `BrokerTest.consumerQueuesSendRejectedMessagesToTheDeadLetterExchange`, `BrokerTest.bothConsumerQueuesAndBothDeadLetterQueuesExist`, `BrokerTest.eachConsumerQueueHasAConsumer`

**Unit tests:** `PriceUpdateListenerTest` reject tests (`brokenJsonIsRejectedWithoutRequeue`, `jsonThatIsNotAPriceEventIsRejected`, `eventWithUnknownSymbolIsRejected`, `eventWithZeroPriceIsRejected`, `eventWithZeroWindowHighIsRejected`, `eventWithoutEventIdIsRejected`, `eventWithoutSourceIsRejected`, `handlerFailureIsRejectedWithoutRequeue`), `AlertTriggeredListenerTest` reject tests (`brokenJsonIsRejectedWithoutRequeue`, `jsonThatIsNotAnAlertEventIsRejected`, `eventWithUnknownSymbolIsRejected`, `eventWithZeroPriceIsRejected`, `eventWithBlankMessageIsRejected`, `handlerFailureIsRejectedWithoutRequeue`)

## UC11 View prices

**Actor:** User

**Preconditions:** The price service is running and has saved at least one price.

**Main flow:**

1. The user opens http://localhost:8081/prices/latest.
2. The price service returns the latest price for each coin with its source label and time.
3. The user sends `GET /prices/BTC/history?minutes=60`.
4. The price service returns the saved BTC prices from the last 60 minutes.

**Alternate flows:**

* 3a. No prices for that coin were saved in that time, for example right after the first start. The price service returns an empty list.

**Postconditions:** Nothing changes.

**Requirements covered:** FR5, NFR6, NFR7

**Acceptance tests:** `PricesTest.latestPricesAreSampleLabeledForAllThreeCoins`, `PricesTest.historyReturnsSavedPricesForOneCoin`

**Unit tests:** `PriceServiceCoinbaseTest.latestPricesShowsTheNewestPriceAndItsSource`, `PriceServiceSampleTest.historyReturnsOldestFirstAndIgnoresSymbolCase`, `PriceServiceSampleTest.historyOnlyReturnsTheRequestedMinutes`, `PriceServiceSampleTest.historyForAnUnknownCoinIsEmpty`, `PriceControllerTest` (all 4 tests)

## Requirement coverage

| Requirement | Use cases |
|---|---|
| FR1 | UC5 |
| FR2 | UC5 |
| FR3 | UC5 |
| FR4 | UC5 |
| FR5 | UC11 |
| FR6 | UC9 |
| FR7 | UC1 |
| FR8 | UC2 |
| FR9 | UC3 |
| FR10 | UC4 |
| FR11 | UC4 |
| FR12 | UC1, UC2, UC3, UC4 |
| FR13 | UC6 |
| FR14 | UC4, UC6 |
| FR15 | UC1 |
| FR16 | UC7 |
| FR17 | UC7 |
| FR18 | UC8 |
| FR19 | UC8 |
| FR20 | UC10 |
