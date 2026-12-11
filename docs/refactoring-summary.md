# Refactoring summary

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

These numbers were taken at tag `v2`, with the same command. They count main source code only, not tests.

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
| `price-service/src/main/java/com/ovchiyan/cryptoalert/price/PriceService.java` | 126 |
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
| Total | 2355 |
