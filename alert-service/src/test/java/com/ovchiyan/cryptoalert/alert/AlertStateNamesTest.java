package com.ovchiyan.cryptoalert.alert;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/** The state names saved in the database and shown in JSON stay the same as in version 1. */
class AlertStateNamesTest {

    private final AlertStateConverter converter = new AlertStateConverter();

    @Test
    void eachStateIsSavedAsItsName() {
        assertThat(converter.convertToDatabaseColumn(AlertState.ACTIVE)).isEqualTo("ACTIVE");
        assertThat(converter.convertToDatabaseColumn(AlertState.TRIGGERED)).isEqualTo("TRIGGERED");
        assertThat(converter.convertToDatabaseColumn(AlertState.SNOOZED)).isEqualTo("SNOOZED");
    }

    @Test
    void eachNameReadsBackAsTheSameStateObject() {
        assertThat(converter.convertToEntityAttribute("ACTIVE")).isSameAs(AlertState.ACTIVE);
        assertThat(converter.convertToEntityAttribute("TRIGGERED")).isSameAs(AlertState.TRIGGERED);
        assertThat(converter.convertToEntityAttribute("SNOOZED")).isSameAs(AlertState.SNOOZED);
    }

    @Test
    void unknownNameIsAnError() {
        assertThatThrownBy(() -> AlertState.fromName("SLEEPING")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void jsonShowsTheStateAsPlainText() {
        assertThat(JsonMapper.builder().build().writeValueAsString(AlertState.SNOOZED)).isEqualTo("\"SNOOZED\"");
    }
}
