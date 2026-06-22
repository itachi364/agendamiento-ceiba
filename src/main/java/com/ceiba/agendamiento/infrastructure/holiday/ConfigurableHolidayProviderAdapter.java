package com.ceiba.agendamiento.infrastructure.holiday;

import com.ceiba.agendamiento.domain.port.HolidayProviderPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class ConfigurableHolidayProviderAdapter implements HolidayProviderPort {

    private final Set<LocalDate> holidays;

    public ConfigurableHolidayProviderAdapter(@Value("${app.holidays.dates:}") String configuredDates) {
        this.holidays = parse(configuredDates);
    }

    @Override
    public boolean isHoliday(LocalDate date) {
        return holidays.contains(date);
    }

    private Set<LocalDate> parse(String configuredDates) {
        if (configuredDates == null || configuredDates.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(configuredDates.split(","))
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .map(LocalDate::parse)
                .collect(Collectors.toUnmodifiableSet());
    }
}