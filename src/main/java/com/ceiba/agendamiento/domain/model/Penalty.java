package com.ceiba.agendamiento.domain.model;

import com.ceiba.agendamiento.domain.exception.DomainErrorCode;
import com.ceiba.agendamiento.domain.exception.DomainException;

import java.time.LocalDateTime;

public record Penalty(
        String id,
        String patientId,
        String appointmentId,
        LocalDateTime createdAt,
        String reason
) {

    public Penalty {
        requireText(id, "El id de la penalizacion es obligatorio.");
        requireText(patientId, "El id del paciente es obligatorio.");
        requireText(appointmentId, "El id de la cita es obligatorio.");
        requireText(reason, "La razon de la penalizacion es obligatoria.");
        if (createdAt == null) {
            throw new DomainException(DomainErrorCode.INVALID_PENALTY, "La fecha de penalizacion es obligatoria.");
        }
    }

    private static void requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new DomainException(DomainErrorCode.INVALID_PENALTY, message);
        }
    }
}