package com.ceiba.agendamiento.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record CreateAppointmentRequest(
        @NotBlank(message = "El id del paciente es obligatorio.")
        String patientId,

        @NotBlank(message = "El id del medico es obligatorio.")
        String doctorId,

        @NotNull(message = "La fecha y hora de la cita es obligatoria.")
        LocalDateTime scheduledAt
) {
}