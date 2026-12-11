package com.ovchiyan.cryptoalert.price.client;

/** A price client has no price for a coin right now. PriceService skips that coin for this poll. */
public class PriceUnavailableException extends RuntimeException {

    public PriceUnavailableException(String message) {
        super(message);
    }

    public PriceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
