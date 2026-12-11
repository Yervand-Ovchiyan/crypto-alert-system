# Design patterns

Version 2 (tag `v2`) has seven counted patterns. Every class with a role in one of them starts with a Javadoc header in the same shape, for example `Pattern: Strategy (concrete strategy).`, so they are easy to find with a search for `Pattern:`.

## The seven patterns

| # | Pattern | Role in this system | Main files | Why it fits |
|---|---|---|---|---|
| 1 | Observer | The price service publishes price events and the alert service subscribes. The alert service publishes alert events and the notification service subscribes. In code, `EventPublisher` is the subject and the two listeners are the observers. | [EventPublisher.java](../common/src/main/java/com/ovchiyan/cryptoalert/common/messaging/EventPublisher.java), [PriceUpdateListener.java](../alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/PriceUpdateListener.java), [AlertTriggeredListener.java](../notification-service/src/main/java/com/ovchiyan/cryptoalert/notification/AlertTriggeredListener.java) | A publisher does not know who listens. A new subscriber is a new queue and binding, with no change to the publisher. |
| 2 | Strategy | One class per rule type behind the `AlertRule` interface. Each one decides if a price event matches and writes the message. | [AlertRule.java](../alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/rule/AlertRule.java), [PriceAboveRule.java](../alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/rule/PriceAboveRule.java), [PriceBelowRule.java](../alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/rule/PriceBelowRule.java), [PercentDropRule.java](../alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/rule/PercentDropRule.java) | Each rule type has its own check. A new rule type is one new class. |
| 3 | Factory (simple factory) | `AlertRuleFactory` turns a rule type and threshold, from a REST request or from the database, into the right rule object. It also checks the threshold range. | [AlertRuleFactory.java](../alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/rule/AlertRuleFactory.java) | It is the only place that picks a class by rule type, so the rest of the code never switches on it. |
| 4 | Adapter | `CoinbasePriceClient` turns Coinbase's JSON into our own `PriceQuote` record behind the `PriceClient` interface. `SamplePriceClient` does the same for the demo script. | [PriceClient.java](../price-service/src/main/java/com/ovchiyan/cryptoalert/price/client/PriceClient.java), [CoinbasePriceClient.java](../price-service/src/main/java/com/ovchiyan/cryptoalert/price/client/CoinbasePriceClient.java), [SamplePriceClient.java](../price-service/src/main/java/com/ovchiyan/cryptoalert/price/client/SamplePriceClient.java) | The rest of the system never sees Coinbase's shape, and the price source can be swapped with one setting. |
| 5 | Proxy | `CachingPriceClient` wraps the real client, has the same interface, keeps the last good quote, and returns it labeled `CACHED` when the real call fails. | [CachingPriceClient.java](../price-service/src/main/java/com/ovchiyan/cryptoalert/price/client/CachingPriceClient.java), [PriceClientConfig.java](../price-service/src/main/java/com/ovchiyan/cryptoalert/price/config/PriceClientConfig.java) | It adds caching and fallback without changing the Coinbase client or `PriceService`. |
| 6 | Template Method | `EventConsumer` has the final method `consume` with the fixed steps: receive, validate, handle, acknowledge. Each listener only writes `validate` and `handle`. | [EventConsumer.java](../common/src/main/java/com/ovchiyan/cryptoalert/common/messaging/EventConsumer.java), [PriceUpdateListener.java](../alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/PriceUpdateListener.java), [AlertTriggeredListener.java](../notification-service/src/main/java/com/ovchiyan/cryptoalert/notification/AlertTriggeredListener.java) | Both consumers follow the same safe steps, and the ack and reject code is written once. |
| 7 | State | One class per alert state. `Alert` is the context and passes each action to its current state, which decides what is allowed. | [AlertState.java](../alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/AlertState.java), [ActiveState.java](../alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/state/ActiveState.java), [TriggeredState.java](../alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/state/TriggeredState.java), [SnoozedState.java](../alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/state/SnoozedState.java), [Alert.java](../alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/Alert.java) | Each state owns its rules, which stops an alert from firing twice and replaces the if statements on the state field. |

The class diagrams below show the patterns in each part of the code.

The alert service holds Strategy, Factory, State, and the Facade.

![Alert service class diagram, version 2](uml/class-alert-v2.png)

The price service holds the Adapter and the Proxy.

![Price service class diagram, version 2](uml/class-price-v2.png)

The `common` module holds the Template Method and the subject side of Observer.

![Common messaging class diagram](uml/class-common-messaging.png)

The state diagram shows the three alert states and the actions that move between them.

![Alert state diagram](uml/state-alert.png)

## How the patterns were chosen

I did not pick patterns first and then look for a place to put them. I built version 1 as a plain first draft and looked at where the code hurt. Each pattern answers one of those problems:

* `AlertService` had a switch on rule type. Adding a rule type meant editing that switch, the input checks, and the message code. That became Strategy for the checks and Factory for picking the class.
* The same service had if statements on the state field in several methods. Forgetting one would let an alert fire twice. That became State.
* `PriceService` did the Coinbase call, the JSON reading, the cache, and the sample file in one class. That became Adapter for the two sources and Proxy for the cache.
* The two listeners had the same receive, validate, ack, and reject code, written twice. That became Template Method.
* Observer was there from the start. It is the reason to use a message broker at all, so version 2 only named the roles in code.

A pattern was only counted if it has its own classes, a test, and a clear role I can point at in the code.

## Backup pattern: Facade

`AlertService` is a Facade. The REST controller and the price listener only call its public methods. Behind it are the rule factory, the rule strategies, the alert states, the repository, and the event publisher. The callers never touch those parts.

Its public methods are the same in version 1 and version 2. That is why the version 1 unit tests for `AlertService` still pass without changes. It is the backup if one of the seven is not accepted.

File: [AlertService.java](../alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/AlertService.java)

## Also present, not counted

These patterns are in the code too, but I do not count them, because Spring or RabbitMQ gives them for free or they come from a different catalog.

| Pattern | Where | Why it is not counted |
|---|---|---|
| Repository | [AlertRepository.java](../alert-service/src/main/java/com/ovchiyan/cryptoalert/alert/AlertRepository.java), [PriceObservationRepository.java](../price-service/src/main/java/com/ovchiyan/cryptoalert/price/PriceObservationRepository.java), [NotificationRepository.java](../notification-service/src/main/java/com/ovchiyan/cryptoalert/notification/NotificationRepository.java) | Spring Data writes the class. I only declare the interface. |
| Singleton | every Spring bean, and the three shared state objects in `AlertState` | Spring makes one of each bean. I did not write a Singleton class. |
| Publish Subscribe Channel | the topic exchanges `crypto.prices` and `crypto.alerts` | This is the messaging form of Observer, from *Enterprise Integration Patterns* by Hohpe and Woolf. RabbitMQ does the work. |
| Dead Letter Channel | `crypto.dlx` and the two `.dlq` queues, set up in each service's `RabbitTopologyConfig` | From *Enterprise Integration Patterns*. RabbitMQ moves the message. My code only rejects it. |
| Idempotent Receiver | [NotificationService.java](../notification-service/src/main/java/com/ovchiyan/cryptoalert/notification/NotificationService.java) skips an `eventId` it already saved | From *Enterprise Integration Patterns*. It is a few lines in one method, not a group of classes. |
