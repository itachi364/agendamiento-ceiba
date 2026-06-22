package com.ceiba.agendamiento.application.usecase;

import java.time.LocalDate;

public record DoctorAvailabilityQuery(
        String doctorId,
        LocalDate startDate,
        LocalDate endDate
) {
}