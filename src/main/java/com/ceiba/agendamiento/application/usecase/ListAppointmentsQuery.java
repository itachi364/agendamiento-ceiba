package com.ceiba.agendamiento.application.usecase;

import com.ceiba.agendamiento.domain.model.AppointmentStatus;

import java.time.LocalDateTime;

public record ListAppointmentsQuery(
        String doctorId,
        String patientId,
        AppointmentStatus status,
        LocalDateTime startDateTime,
        LocalDateTime endDateTime
) {
}