package com.ovchiyan.cryptoalert.alert;

/** The lifecycle of an alert rule. Only ACTIVE rules are checked against prices. */
public enum AlertState {
    ACTIVE,
    TRIGGERED,
    SNOOZED
}
