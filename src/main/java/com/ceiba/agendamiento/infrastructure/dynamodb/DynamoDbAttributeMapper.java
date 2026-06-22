package com.ceiba.agendamiento.infrastructure.dynamodb;

import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.time.LocalDate;
import java.time.LocalDateTime;

final class DynamoDbAttributeMapper {

    private DynamoDbAttributeMapper() {
    }

    static AttributeValue text(String value) {
        return value == null ? AttributeValue.fromNul(true) : AttributeValue.fromS(value);
    }

    static AttributeValue date(LocalDate value) {
        return value == null ? AttributeValue.fromNul(true) : AttributeValue.fromS(value.toString());
    }

    static AttributeValue dateTime(LocalDateTime value) {
        return value == null ? AttributeValue.fromNul(true) : AttributeValue.fromS(value.toString());
    }

    static AttributeValue number(long value) {
        return AttributeValue.fromN(Long.toString(value));
    }

    static String stringValue(AttributeValue value) {
        return value == null || Boolean.TRUE.equals(value.nul()) ? null : value.s();
    }

    static LocalDate localDateValue(AttributeValue value) {
        String text = stringValue(value);
        return text == null ? null : LocalDate.parse(text);
    }

    static LocalDateTime localDateTimeValue(AttributeValue value) {
        String text = stringValue(value);
        return text == null ? null : LocalDateTime.parse(text);
    }
}