package com.ovchiyan.cryptoalert.alert;

/** No alert rule has the given id. Maps to 404. */
public class AlertNotFoundException extends RuntimeException {

    public AlertNotFoundException(long id) {
        super("No alert rule with id " + id);
    }
}
