package com.ceiba.agendamiento.application.service;

import com.ceiba.agendamiento.domain.exception.DomainErrorCode;
import com.ceiba.agendamiento.domain.exception.DomainException;
import com.ceiba.agendamiento.domain.policy.AppointmentConflictPolicy;
import com.ceiba.agendamiento.domain.policy.PenaltyPolicy;
import com.ceiba.agendamiento.domain.policy.SchedulePolicy;
import com.ceiba.agendamiento.domain.port.DoctorRepositoryPort;
import com.ceiba.agendamiento.domain.port.PatientRepositoryPort;

import java.time.LocalDateTime;
import java.util.Objects;

public class AppointmentBookingValidator {

    private final DoctorRepositoryPort doctorRepository;
    private final PatientRepositoryPort patientRepository;
    private final SchedulePolicy schedulePolicy;
    private final AppointmentConflictPolicy conflictPolicy;
    private final PenaltyPolicy penaltyPolicy;

    public AppointmentBookingValidator(DoctorRepositoryPort doctorRepository,
                                       PatientRepositoryPort patientRepository,
                                       SchedulePolicy schedulePolicy,
                                       AppointmentConflictPolicy conflictPolicy,
                                       PenaltyPolicy penaltyPolicy) {
        this.doctorRepository = Objects.requireNonNull(doctorRepository, "doctorRepository es obligatorio.");
        this.patientRepository = Objects.requireNonNull(patientRepository, "patientRepository es obligatorio.");
        this.schedulePolicy = Objects.requireNonNull(schedulePolicy, "schedulePolicy es obligatorio.");
        this.conflictPolicy = Objects.requireNonNull(conflictPolicy, "conflictPolicy es obligatorio.");
        this.penaltyPolicy = Objects.requireNonNull(penaltyPolicy, "penaltyPolicy es obligatorio.");
    }

    public void validate(String patientId, String doctorId, LocalDateTime scheduledAt) {
        ensureDoctorExists(doctorId);
        ensurePatientExists(patientId);
        schedulePolicy.validateBookableSlot(scheduledAt);
        penaltyPolicy.validatePatientCanBook(patientId);
        conflictPolicy.validateDoctorAvailability(doctorId, scheduledAt);
        conflictPolicy.validatePatientAvailability(patientId, scheduledAt);
    }

    private void ensureDoctorExists(String doctorId) {
        if (doctorId == null || doctorId.isBlank()) {
            throw new DomainException(DomainErrorCode.DOCTOR_NOT_FOUND, "El medico no existe.");
        }
        if (doctorRepository.findById(doctorId).isEmpty()) {
            throw new DomainException(DomainErrorCode.DOCTOR_NOT_FOUND, "El medico no existe.");
        }
    }

    private void ensurePatientExists(String patientId) {
        if (patientId == null || patientId.isBlank()) {
            throw new DomainException(DomainErrorCode.PATIENT_NOT_FOUND, "El paciente no existe.");
        }
        if (patientRepository.findById(patientId).isEmpty()) {
            throw new DomainException(DomainErrorCode.PATIENT_NOT_FOUND, "El paciente no existe.");
        }
    }
}
