package com.ceiba.agendamiento.domain.policy;

import com.ceiba.agendamiento.domain.exception.DomainErrorCode;
import com.ceiba.agendamiento.domain.exception.DomainException;
import com.ceiba.agendamiento.domain.port.AppointmentRepositoryPort;

import java.time.LocalDateTime;
import java.util.Objects;

public class AppointmentConflictPolicy {

    private final AppointmentRepositoryPort appointmentRepository;

    public AppointmentConflictPolicy(AppointmentRepositoryPort appointmentRepository) {
        this.appointmentRepository = Objects.requireNonNull(appointmentRepository, "appointmentRepository es obligatorio.");
    }

    public void validateDoctorAvailability(String doctorId, LocalDateTime scheduledAt) {
        if (appointmentRepository.existsScheduledByDoctorAndScheduledAt(doctorId, scheduledAt)) {
            throw new DomainException(DomainErrorCode.DOCTOR_SLOT_CONFLICT,
                    "El medico ya tiene una cita programada en esta franja horaria.");
        }
    }

    public void validatePatientAvailability(String patientId, LocalDateTime scheduledAt) {
        if (appointmentRepository.existsScheduledByPatientAndScheduledAt(patientId, scheduledAt)) {
            throw new DomainException(DomainErrorCode.PATIENT_SLOT_CONFLICT,
                    "El paciente ya tiene una cita programada en esta franja horaria.");
        }
    }
}