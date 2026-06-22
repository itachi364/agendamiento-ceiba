package com.ceiba.agendamiento.domain.policy;

import com.ceiba.agendamiento.application.usecase.InMemoryAppointmentRepository;
import com.ceiba.agendamiento.domain.exception.DomainErrorCode;
import com.ceiba.agendamiento.domain.exception.DomainException;
import com.ceiba.agendamiento.domain.model.Appointment;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AppointmentConflictPolicyTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 6, 20, 10, 0);
    private static final LocalDateTime SLOT = LocalDateTime.of(2026, 6, 22, 8, 0);

    @Test
    void acceptsAvailableDoctorSlot() {
        new AppointmentConflictPolicy(new InMemoryAppointmentRepository()).validateDoctorAvailability("doc-1", SLOT);
    }

    @Test
    void rejectsOccupiedDoctorSlot() {
        InMemoryAppointmentRepository repository = new InMemoryAppointmentRepository();
        repository.save(Appointment.scheduled("app-1", "pat-1", "doc-1", SLOT, NOW));

        assertThatThrownBy(() -> new AppointmentConflictPolicy(repository).validateDoctorAvailability("doc-1", SLOT))
                .isInstanceOfSatisfying(DomainException.class,
                        error -> assertThat(error.code()).isEqualTo(DomainErrorCode.DOCTOR_SLOT_CONFLICT));
    }

    @Test
    void acceptsAvailablePatientSlot() {
        new AppointmentConflictPolicy(new InMemoryAppointmentRepository()).validatePatientAvailability("pat-1", SLOT);
    }

    @Test
    void rejectsOccupiedPatientSlot() {
        InMemoryAppointmentRepository repository = new InMemoryAppointmentRepository();
        repository.save(Appointment.scheduled("app-1", "pat-1", "doc-1", SLOT, NOW));

        assertThatThrownBy(() -> new AppointmentConflictPolicy(repository).validatePatientAvailability("pat-1", SLOT))
                .isInstanceOfSatisfying(DomainException.class,
                        error -> assertThat(error.code()).isEqualTo(DomainErrorCode.PATIENT_SLOT_CONFLICT));
    }
}