package com.ovchiyan.cryptoalert.common;

/**
 * Every RabbitMQ exchange, queue, and routing key name used in the system.
 * No other class types these names as strings. See section 6 of docs/design-decisions.md.
 */
public final class MessagingNames {

    // Exchanges
    public static final String PRICES_EXCHANGE = "crypto.prices";
    public static final String ALERTS_EXCHANGE = "crypto.alerts";
    public static final String DEAD_LETTER_EXCHANGE = "crypto.dlx";

    // Routing key prefixes. The coin symbol goes after the dot, for example "price.BTC".
    public static final String PRICE_ROUTING_KEY_PREFIX = "price.";
    public static final String ALERT_TRIGGERED_ROUTING_KEY_PREFIX = "alert.triggered.";

    // Binding patterns for the consumer queues. "*" matches one word, so any coin.
    public static final String PRICE_UPDATES_BINDING_KEY = PRICE_ROUTING_KEY_PREFIX + "*";
    public static final String ALERT_TRIGGERED_BINDING_KEY = ALERT_TRIGGERED_ROUTING_KEY_PREFIX + "*";

    // Consumer queues
    public static final String PRICE_UPDATES_QUEUE = "alert-service.price-updates";
    public static final String ALERT_TRIGGERED_QUEUE = "notification-service.alert-triggered";

    // Dead letter queues. Each one is bound to crypto.dlx with its own name as the routing key.
    public static final String DEAD_LETTER_QUEUE_SUFFIX = ".dlq";
    public static final String PRICE_UPDATES_DLQ = PRICE_UPDATES_QUEUE + DEAD_LETTER_QUEUE_SUFFIX;
    public static final String ALERT_TRIGGERED_DLQ = ALERT_TRIGGERED_QUEUE + DEAD_LETTER_QUEUE_SUFFIX;

    // Queue argument names RabbitMQ reads to send rejected messages to the dead letter exchange
    public static final String DEAD_LETTER_EXCHANGE_ARGUMENT = "x-dead-letter-exchange";
    public static final String DEAD_LETTER_ROUTING_KEY_ARGUMENT = "x-dead-letter-routing-key";

    private MessagingNames() {
    }

    /** Routing key for a price updated event, for example "price.BTC". */
    public static String priceRoutingKey(String symbol) {
        return PRICE_ROUTING_KEY_PREFIX + symbol;
    }

    /** Routing key for an alert triggered event, for example "alert.triggered.BTC". */
    public static String alertTriggeredRoutingKey(String symbol) {
        return ALERT_TRIGGERED_ROUTING_KEY_PREFIX + symbol;
    }
}
