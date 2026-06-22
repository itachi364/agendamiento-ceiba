package com.ceiba.agendamiento.domain.model;

import com.ceiba.agendamiento.domain.exception.DomainErrorCode;
import com.ceiba.agendamiento.domain.exception.DomainException;

import java.time.LocalDateTime;

public record Appointment(
        String id,
        String patientId,
        String doctorId,
        LocalDateTime scheduledAt,
        AppointmentStatus status,
        LocalDateTime cancelledAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {

    public Appointment {
        requireText(id, "El id de la cita es obligatorio.");
        requireText(patientId, "El id del paciente es obligatorio.");
        requireText(doctorId, "El id del medico es obligatorio.");
        if (scheduledAt == null) {
            throw invalid("La fecha y hora de la cita es obligatoria.");
        }
        if (status == null) {
            throw invalid("El estado de la cita es obligatorio.");
        }
        if (createdAt == null) {
            throw invalid("La fecha de creacion de la cita es obligatoria.");
        }
        if (updatedAt == null) {
            throw invalid("La fecha de actualizacion de la cita es obligatoria.");
        }
        if (status == AppointmentStatus.CANCELADA && cancelledAt == null) {
            throw invalid("La fecha de cancelacion es obligatoria para citas canceladas.");
        }
        if (status != AppointmentStatus.CANCELADA && cancelledAt != null) {
            throw invalid("Solo las citas canceladas pueden tener fecha de cancelacion.");
        }
    }

    public static Appointment scheduled(String id, String patientId, String doctorId, LocalDateTime scheduledAt,
                                        LocalDateTime now) {
        return new Appointment(id, patientId, doctorId, scheduledAt, AppointmentStatus.PROGRAMADA, null, now, now);
    }

    public Appointment cancel(LocalDateTime cancellationTime) {
        if (status == AppointmentStatus.CANCELADA) {
            throw new DomainException(DomainErrorCode.APPOINTMENT_ALREADY_CANCELLED, "La cita ya esta cancelada.");
        }
        if (cancellationTime == null) {
            throw invalid("La fecha de cancelacion es obligatoria.");
        }
        return new Appointment(id, patientId, doctorId, scheduledAt, AppointmentStatus.CANCELADA,
                cancellationTime, createdAt, cancellationTime);
    }

    private static void requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw invalid(message);
        }
    }

    private static DomainException invalid(String message) {
        return new DomainException(DomainErrorCode.INVALID_APPOINTMENT, message);
    }
}