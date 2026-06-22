package com.ceiba.agendamiento.infrastructure.dynamodb;

import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class AwsDynamoDbAttributeMapperTest {

    @Test
    void mapsTextValues() {
        assertThat(DynamoDbAttributeMapper.text("value").s()).isEqualTo("value");
        assertThat(DynamoDbAttributeMapper.stringValue(AttributeValue.fromS("value"))).isEqualTo("value");
    }

    @Test
    void mapsNullTextValues() {
        AttributeValue value = DynamoDbAttributeMapper.text(null);

        assertThat(value.nul()).isTrue();
        assertThat(DynamoDbAttributeMapper.stringValue(null)).isNull();
        assertThat(DynamoDbAttributeMapper.stringValue(value)).isNull();
    }

    @Test
    void mapsDatesAndDateTimes() {
        LocalDate date = LocalDate.of(2026, 6, 21);
        LocalDateTime dateTime = LocalDateTime.of(2026, 6, 21, 12, 0);

        assertThat(DynamoDbAttributeMapper.localDateValue(DynamoDbAttributeMapper.date(date))).isEqualTo(date);
        assertThat(DynamoDbAttributeMapper.localDateTimeValue(DynamoDbAttributeMapper.dateTime(dateTime))).isEqualTo(dateTime);
    }

    @Test
    void mapsNullDatesAndNumbers() {
        assertThat(DynamoDbAttributeMapper.localDateValue(DynamoDbAttributeMapper.date(null))).isNull();
        assertThat(DynamoDbAttributeMapper.localDateTimeValue(DynamoDbAttributeMapper.dateTime(null))).isNull();
        assertThat(DynamoDbAttributeMapper.number(10).n()).isEqualTo("10");
    }
}