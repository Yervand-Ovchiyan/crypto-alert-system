package com.ovchiyan.cryptoalert.common.event;

/** Where a price came from. Every event carries it, so sample data is never shown as live. */
public enum PriceSource {
    /** A fresh price from Coinbase. */
    LIVE,
    /** The last good Coinbase price, used because the latest call failed. */
    CACHED,
    /** A scripted price from sample-prices.json in demo mode. */
    SAMPLE
}
