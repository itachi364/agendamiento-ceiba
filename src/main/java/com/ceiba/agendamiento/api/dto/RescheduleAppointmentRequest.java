package com.ceiba.agendamiento.api.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record RescheduleAppointmentRequest(
        @NotNull(message = "La nueva fecha y hora de la cita es obligatoria.")
        LocalDateTime newScheduledAt
) {
}