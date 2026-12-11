package com.ovchiyan.cryptoalert.alert;

/** Bad input from the user, for example an unknown coin or a threshold out of range. Maps to 400. */
public class InvalidAlertException extends RuntimeException {

    public InvalidAlertException(String message) {
        super(message);
    }
}
