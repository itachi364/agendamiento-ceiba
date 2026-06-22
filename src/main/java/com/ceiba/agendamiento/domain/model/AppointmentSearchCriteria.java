package com.ceiba.agendamiento.domain.model;

import java.time.LocalDateTime;

public record AppointmentSearchCriteria(
        String doctorId,
        String patientId,
        AppointmentStatus status,
        LocalDateTime startDateTime,
        LocalDateTime endDateTime
) {
}