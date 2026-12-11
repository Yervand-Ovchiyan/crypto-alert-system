package com.ovchiyan.cryptoalert.common.event;

/** The kinds of alert rule a user can create. */
public enum RuleType {
    /** Fires when the price is at or above the threshold. */
    PRICE_ABOVE,
    /** Fires when the price is at or below the threshold. */
    PRICE_BELOW,
    /** Fires when the drop from the 60 minute high, in percent, is at or above the threshold. */
    PERCENT_DROP
}
