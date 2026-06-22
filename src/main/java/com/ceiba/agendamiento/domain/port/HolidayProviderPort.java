package com.ceiba.agendamiento.domain.port;

import java.time.LocalDate;

@FunctionalInterface
public interface HolidayProviderPort {

    boolean isHoliday(LocalDate date);
}