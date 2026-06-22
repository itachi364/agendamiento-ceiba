package com.ceiba.agendamiento.infrastructure.holiday;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class ConfigurableHolidayProviderAdapterTest {

    @Test
    void returnsFalseWhenNoHolidaysAreConfigured() {
        assertThat(new ConfigurableHolidayProviderAdapter(null).isHoliday(LocalDate.of(2026, 1, 1))).isFalse();
        assertThat(new ConfigurableHolidayProviderAdapter(" ").isHoliday(LocalDate.of(2026, 1, 1))).isFalse();
    }

    @Test
    void readsConfiguredHolidayDates() {
        ConfigurableHolidayProviderAdapter adapter = new ConfigurableHolidayProviderAdapter("2026-01-01, , 2026-12-25");

        assertThat(adapter.isHoliday(LocalDate.of(2026, 1, 1))).isTrue();
        assertThat(adapter.isHoliday(LocalDate.of(2026, 6, 21))).isFalse();
    }
}