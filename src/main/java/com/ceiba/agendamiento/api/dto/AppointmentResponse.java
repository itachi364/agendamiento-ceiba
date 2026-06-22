package com.ceiba.agendamiento.api.dto;

import com.ceiba.agendamiento.domain.model.AppointmentStatus;

import java.time.LocalDateTime;

public record AppointmentResponse(
        String id,
        String patientId,
        String doctorId,
        LocalDateTime scheduledAt,
        AppointmentStatus status,
        LocalDateTime cancelledAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}