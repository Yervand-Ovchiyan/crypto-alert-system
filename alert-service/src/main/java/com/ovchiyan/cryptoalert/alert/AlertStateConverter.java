package com.ovchiyan.cryptoalert.alert;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Saves an AlertState as its name (ACTIVE, TRIGGERED, SNOOZED), the same text version 1 saved. */
@Converter(autoApply = true)
public class AlertStateConverter implements AttributeConverter<AlertState, String> {

    @Override
    public String convertToDatabaseColumn(AlertState state) {
        return state == null ? null : state.name();
    }

    @Override
    public AlertState convertToEntityAttribute(String name) {
        return name == null ? null : AlertState.fromName(name);
    }
}
