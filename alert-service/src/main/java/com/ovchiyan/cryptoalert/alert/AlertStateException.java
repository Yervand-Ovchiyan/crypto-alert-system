package com.ovchiyan.cryptoalert.alert;

/** The rule's current state does not allow this action, for example re-arming an ACTIVE rule. Maps to 409. */
public class AlertStateException extends RuntimeException {

    public AlertStateException(String message) {
        super(message);
    }
}
