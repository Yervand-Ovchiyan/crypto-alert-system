# Refactoring summary

Version 1 (tag `v1`) is the first working build. Version 2 (tag `v2`) is the same system after the refactor into design patterns. The REST API, the events, the queues, and the behavior are the same. This file says what changed, why, and how big the code is before and after.

The class diagrams below show the alert service before and after.

![Alert service class diagram, version 1](uml/class-alert-v1.png)

![Alert service class diagram, version 2](uml/class-alert-v2.png)

## Before, after, benefit

### Price source

* **Before:** `PriceService` (251 lines) made the Coinbase call itself, read the JSON as a tree, and had a flag for sample mode with the sample steps in the same class.
* **After:** a `PriceClient` interface with two Adapters, `CoinbasePriceClient` and `SamplePriceClient`. `PriceClientConfig` picks one from the `PRICE_SOURCE` setting. `PriceService` is 127 lines and only saves, works out the window high, and publishes.
* **Benefit:** a new price source is one new class. The Coinbase JSON shape stays inside one class, and each source is tested on its own.

### Caching

* **Before:** the last good price map and the fallback if statements were inside `PriceService`, mixed with the HTTP call.
* **After:** `CachingPriceClient` is a Proxy around the real client, with the same interface.
* **Benefit:** caching can be tested with a fake client that fails on purpose. The Coinbase client knows nothing about caching, and `PriceService` does not know caching exists.

### Consumers

* **Before:** `PriceUpdateListener` (89 lines) and `AlertTriggeredListener` (93 lines) each wrote out the full receive, validate, handle, and acknowledge code. Most of it was the same in both.
* **After:** the abstract `EventConsumer` in `common` has the final `consume` method with the four steps. The listeners are 57 and 60 lines and only write `validate` and `handle`.
* **Benefit:** the ack and reject rules are written and tested once. A new consumer can not forget to reject a broken message.

### Rule checks

* **Before:** `AlertService.evaluate` had a switch on the rule type with the check and the message text for each type inline.
* **After:** an `AlertRule` interface with three Strategies: `PriceAboveRule`, `PriceBelowRule`, and `PercentDropRule`.
* **Benefit:** each rule is a small record with its own tests at the exact boundaries. A new rule type is one new class.

### Rule creation

* **Before:** `AlertService.createAlert` parsed the type and checked the threshold range inline.
* **After:** `AlertRuleFactory` turns the type and threshold into a rule object, and checks the range while it does.
* **Benefit:** the only switch on rule type in the alert service is in the factory. Both the REST request and the saved alert go through the same checks.

### Alert lifecycle

* **Before:** `AlertState` was an enum, and `AlertService` had if statements on it in snooze, re-arm, and evaluate.
* **After:** `AlertState` is an interface with `ActiveState`, `TriggeredState`, and `SnoozedState`. `Alert` passes each action to its current state. `AlertStateConverter` saves the state name, so old version 1 rows still load.
* **Benefit:** each state says what it allows in one place. A TRIGGERED alert can not fire twice, and a wrong move always returns the same 409.

### Alert service facade

* **Before:** `AlertService` was 244 lines and did everything itself.
* **After:** `AlertService` is a Facade of 144 lines. It calls the factory, the rules, the states, the repository, and the publisher. Its public methods did not change.
* **Benefit:** the controller and the listener still call the same methods, so the version 1 tests for `AlertService` pass without edits. Each method is short enough to read in one look.

### Observer roles

* **Before:** the publish and subscribe was already there through RabbitMQ, but nothing in the code named it.
* **After:** `EventPublisher` has the header for the subject, and both listeners for the observer. Each `RabbitTopologyConfig` marks the binding that subscribes the queue.
* **Benefit:** the pattern is easy to find in the code and to show on the RabbitMQ management page. No behavior changed.

## Total comparison

| | Version 1 | Version 2 |
|---|---|---|
| Main source files | 41 | 60 |
| Main source lines | 1844 | 2356 |
| Largest class | `PriceService`, 251 lines | `AlertService`, 144 lines |
| `AlertService` | 244 lines | 144 lines |
| `PriceService` | 251 lines | 127 lines |
| Test files | 22 | 37 |

Version 2 has 512 more lines in 19 more files. The new lines are mostly class headers, interfaces, and the Javadoc pattern headers. In return no class is over 150 lines, and each part can be tested on its own.

The refactor did not change behavior:

* `git diff --stat v1 v2 -- acceptance-tests` is empty. The acceptance tests that pass on version 2 are the same ones written for version 1.
* No unit test that existed at `v1` was changed or deleted in `v2`. Version 2 only added 15 new test files for the pattern classes.

## Version 1 line counts

These numbers were taken at tag `v1`, with `git ls-files '*/src/main/java/*.java' | xargs wc -l`. They count main source code only, not tests.

| File | Lines |
|---|---|
| `alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/Alert.java` | 102 |
| `alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/AlertController.java` | 92 |
| `alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/AlertExceptionHandler.java` | 36 |
| `alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/AlertNotFoundException.java` | 9 |
| `alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/AlertRepository.java` | 10 |
| `alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/AlertResponse.java` | 17 |
| `alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/AlertService.java` | 244 |
| `alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/AlertServiceApplication.java` | 12 |
| `alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/AlertState.java` | 8 |
| `alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/AlertStateException.java` | 9 |
| `alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/CreateAlertRequest.java` | 17 |
| `alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/InvalidAlertException.java` | 9 |
| `alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/PriceUpdateListener.java` | 89 |
| `alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/config/AlertServiceConfig.java` | 24 |
| `alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/config/RabbitTopologyConfig.java` | 59 |
| `common/src/main/java/com/ovchiyan/cryptoalert/common/MessagingNames.java` | 47 |
| `common/src/main/java/com/ovchiyan/cryptoalert/common/event/AlertTriggeredEvent.java` | 18 |
| `common/src/main/java/com/ovchiyan/cryptoalert/common/event/PriceSource.java` | 11 |
| `common/src/main/java/com/ovchiyan/cryptoalert/common/event/PriceUpdatedEvent.java` | 20 |
| `common/src/main/java/com/ovchiyan/cryptoalert/common/event/RuleType.java` | 11 |
| `common/src/main/java/com/ovchiyan/cryptoalert/common/messaging/EventPublisher.java` | 33 |
| `notification-service/src/main/java/com/ovchiyan/cryptoalert/notification/AlertTriggeredListener.java` | 93 |
| `notification-service/src/main/java/com/ovchiyan/cryptoalert/notification/Notification.java` | 124 |
| `notification-service/src/main/java/com/ovchiyan/cryptoalert/notification/NotificationController.java` | 22 |
| `notification-service/src/main/java/com/ovchiyan/cryptoalert/notification/NotificationRepository.java` | 9 |
| `notification-service/src/main/java/com/ovchiyan/cryptoalert/notification/NotificationResponse.java` | 22 |
| `notification-service/src/main/java/com/ovchiyan/cryptoalert/notification/NotificationService.java` | 114 |
| `notification-service/src/main/java/com/ovchiyan/cryptoalert/notification/NotificationServiceApplication.java` | 12 |
| `notification-service/src/main/java/com/ovchiyan/cryptoalert/notification/config/NotificationServiceConfig.java` | 15 |
| `notification-service/src/main/java/com/ovchiyan/cryptoalert/notification/config/RabbitTopologyConfig.java` | 50 |
| `price-service/src/main/java/com/ovchiyan/cryptoalert/price/PriceController.java` | 30 |
| `price-service/src/main/java/com/ovchiyan/cryptoalert/price/PriceObservation.java` | 69 |
| `price-service/src/main/java/com/ovchiyan/cryptoalert/price/PriceObservationRepository.java` | 24 |
| `price-service/src/main/java/com/ovchiyan/cryptoalert/price/PriceProperties.java` | 18 |
| `price-service/src/main/java/com/ovchiyan/cryptoalert/price/PriceResponse.java` | 9 |
| `price-service/src/main/java/com/ovchiyan/cryptoalert/price/PriceScheduler.java` | 27 |
| `price-service/src/main/java/com/ovchiyan/cryptoalert/price/PriceService.java` | 251 |
| `price-service/src/main/java/com/ovchiyan/cryptoalert/price/PriceServiceApplication.java` | 12 |
| `price-service/src/main/java/com/ovchiyan/cryptoalert/price/config/PriceServiceConfig.java` | 27 |
| `price-service/src/main/java/com/ovchiyan/cryptoalert/price/config/RabbitTopologyConfig.java` | 24 |
| `price-service/src/main/java/com/ovchiyan/cryptoalert/price/config/SchedulingConfig.java` | 15 |
| Total | 1844 |

## Version 2 line counts

These numbers were taken at tag `v2`, with the same command. They count main source code only, not tests. The final review (prompt 10) added one line to `PriceService.java` (an import for a `Locale` fix), so it shows 127 here, one more than at the tag.

| File | Lines |
|---|---|
| `alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/Alert.java` | 127 |
| `alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/AlertController.java` | 92 |
| `alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/AlertExceptionHandler.java` | 36 |
| `alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/AlertNotFoundException.java` | 9 |
| `alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/AlertRepository.java` | 10 |
| `alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/AlertResponse.java` | 23 |
| `alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/AlertService.java` | 144 |
| `alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/AlertServiceApplication.java` | 12 |
| `alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/AlertState.java` | 50 |
| `alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/AlertStateConverter.java` | 19 |
| `alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/AlertStateException.java` | 9 |
| `alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/CreateAlertRequest.java` | 17 |
| `alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/Decimals.java` | 22 |
| `alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/InvalidAlertException.java` | 9 |
| `alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/PriceUpdateListener.java` | 57 |
| `alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/config/AlertServiceConfig.java` | 24 |
| `alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/config/RabbitTopologyConfig.java` | 61 |
| `alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/rule/AlertRule.java` | 21 |
| `alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/rule/AlertRuleFactory.java` | 51 |
| `alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/rule/MoneyText.java` | 21 |
| `alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/rule/PercentDropRule.java` | 41 |
| `alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/rule/PriceAboveRule.java` | 28 |
| `alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/rule/PriceBelowRule.java` | 28 |
| `alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/state/ActiveState.java` | 51 |
| `alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/state/SnoozedState.java` | 63 |
| `alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/state/TriggeredState.java` | 50 |
| `common/src/main/java/com/ovchiyan/cryptoalert/common/MessagingNames.java` | 47 |
| `common/src/main/java/com/ovchiyan/cryptoalert/common/event/AlertTriggeredEvent.java` | 18 |
| `common/src/main/java/com/ovchiyan/cryptoalert/common/event/PriceSource.java` | 11 |
| `common/src/main/java/com/ovchiyan/cryptoalert/common/event/PriceUpdatedEvent.java` | 20 |
| `common/src/main/java/com/ovchiyan/cryptoalert/common/event/RuleType.java` | 11 |
| `common/src/main/java/com/ovchiyan/cryptoalert/common/messaging/EventConsumer.java` | 97 |
| `common/src/main/java/com/ovchiyan/cryptoalert/common/messaging/EventPublisher.java` | 34 |
| `notification-service/src/main/java/com/ovchiyan/cryptoalert/notification/AlertTriggeredListener.java` | 60 |
| `notification-service/src/main/java/com/ovchiyan/cryptoalert/notification/Notification.java` | 132 |
| `notification-service/src/main/java/com/ovchiyan/cryptoalert/notification/NotificationController.java` | 22 |
| `notification-service/src/main/java/com/ovchiyan/cryptoalert/notification/NotificationRepository.java` | 9 |
| `notification-service/src/main/java/com/ovchiyan/cryptoalert/notification/NotificationResponse.java` | 41 |
| `notification-service/src/main/java/com/ovchiyan/cryptoalert/notification/NotificationService.java` | 68 |
| `notification-service/src/main/java/com/ovchiyan/cryptoalert/notification/NotificationServiceApplication.java` | 12 |
| `notification-service/src/main/java/com/ovchiyan/cryptoalert/notification/config/NotificationServiceConfig.java` | 15 |
| `notification-service/src/main/java/com/ovchiyan/cryptoalert/notification/config/RabbitTopologyConfig.java` | 52 |
| `price-service/src/main/java/com/ovchiyan/cryptoalert/price/PriceController.java` | 30 |
| `price-service/src/main/java/com/ovchiyan/cryptoalert/price/PriceObservation.java` | 69 |
| `price-service/src/main/java/com/ovchiyan/cryptoalert/price/PriceObservationRepository.java` | 24 |
| `price-service/src/main/java/com/ovchiyan/cryptoalert/price/PriceProperties.java` | 18 |
| `price-service/src/main/java/com/ovchiyan/cryptoalert/price/PriceResponse.java` | 9 |
| `price-service/src/main/java/com/ovchiyan/cryptoalert/price/PriceScheduler.java` | 27 |
| `price-service/src/main/java/com/ovchiyan/cryptoalert/price/PriceService.java` | 127 |
| `price-service/src/main/java/com/ovchiyan/cryptoalert/price/PriceServiceApplication.java` | 12 |
| `price-service/src/main/java/com/ovchiyan/cryptoalert/price/client/CachingPriceClient.java` | 44 |
| `price-service/src/main/java/com/ovchiyan/cryptoalert/price/client/CoinbasePriceClient.java` | 59 |
| `price-service/src/main/java/com/ovchiyan/cryptoalert/price/client/PriceClient.java` | 12 |
| `price-service/src/main/java/com/ovchiyan/cryptoalert/price/client/PriceQuote.java` | 8 |
| `price-service/src/main/java/com/ovchiyan/cryptoalert/price/client/PriceUnavailableException.java` | 13 |
| `price-service/src/main/java/com/ovchiyan/cryptoalert/price/client/SamplePriceClient.java` | 70 |
| `price-service/src/main/java/com/ovchiyan/cryptoalert/price/config/PriceClientConfig.java` | 44 |
| `price-service/src/main/java/com/ovchiyan/cryptoalert/price/config/PriceServiceConfig.java` | 27 |
| `price-service/src/main/java/com/ovchiyan/cryptoalert/price/config/RabbitTopologyConfig.java` | 24 |
| `price-service/src/main/java/com/ovchiyan/cryptoalert/price/config/SchedulingConfig.java` | 15 |
| Total | 2356 |
