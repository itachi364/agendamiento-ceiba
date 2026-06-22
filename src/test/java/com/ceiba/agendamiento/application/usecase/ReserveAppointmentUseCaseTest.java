package com.ceiba.agendamiento.application.usecase;

import com.ceiba.agendamiento.domain.exception.DomainErrorCode;
import com.ceiba.agendamiento.domain.exception.DomainException;
import com.ceiba.agendamiento.domain.model.Appointment;
import com.ceiba.agendamiento.domain.model.Doctor;
import com.ceiba.agendamiento.domain.model.Patient;
import com.ceiba.agendamiento.domain.model.Penalty;
import com.ceiba.agendamiento.domain.policy.AppointmentConflictPolicy;
import com.ceiba.agendamiento.domain.policy.PenaltyPolicy;
import com.ceiba.agendamiento.domain.policy.SchedulePolicy;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReserveAppointmentUseCaseTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-06-20T10:00:00Z"), ZoneOffset.UTC);
    private static final LocalDateTime SLOT = LocalDateTime.of(2026, 6, 22, 8, 0);

    @Test
    void reservesAppointmentWhenAllRulesPass() {
        Fixture fixture = fixture();

        Appointment appointment = fixture.useCase.execute(new ReserveAppointmentCommand("pat-1", "doc-1", SLOT));

        assertThat(appointment.id()).isEqualTo("app-1");
        assertThat(appointment.patientId()).isEqualTo("pat-1");
        assertThat(appointment.doctorId()).isEqualTo("doc-1");
        assertThat(fixture.appointments.findById("app-1")).contains(appointment);
    }

    @Test
    void rejectsNullCommand() {
        assertThatNullPointerException().isThrownBy(() -> fixture().useCase.execute(null));
    }

    @Test
    void rejectsNullDoctorId() {
        assertDomainError(() -> fixture().useCase.execute(new ReserveAppointmentCommand("pat-1", null, SLOT)), DomainErrorCode.DOCTOR_NOT_FOUND);
    }

    @Test
    void rejectsBlankDoctorId() {
        assertDomainError(() -> fixture().useCase.execute(new ReserveAppointmentCommand("pat-1", " ", SLOT)), DomainErrorCode.DOCTOR_NOT_FOUND);
    }

    @Test
    void rejectsMissingDoctor() {
        assertDomainError(() -> fixture().useCase.execute(new ReserveAppointmentCommand("pat-1", "missing", SLOT)), DomainErrorCode.DOCTOR_NOT_FOUND);
    }

    @Test
    void rejectsNullPatientId() {
        assertDomainError(() -> fixture().useCase.execute(new ReserveAppointmentCommand(null, "doc-1", SLOT)), DomainErrorCode.PATIENT_NOT_FOUND);
    }

    @Test
    void rejectsBlankPatientId() {
        assertDomainError(() -> fixture().useCase.execute(new ReserveAppointmentCommand(" ", "doc-1", SLOT)), DomainErrorCode.PATIENT_NOT_FOUND);
    }

    @Test
    void rejectsMissingPatient() {
        assertDomainError(() -> fixture().useCase.execute(new ReserveAppointmentCommand("missing", "doc-1", SLOT)), DomainErrorCode.PATIENT_NOT_FOUND);
    }

    @Test
    void rejectsInvalidScheduleSlot() {
        assertDomainError(() -> fixture().useCase.execute(new ReserveAppointmentCommand("pat-1", "doc-1", SLOT.withMinute(15))), DomainErrorCode.INVALID_SCHEDULE_SLOT);
    }

    @Test
    void rejectsPatientBlockedByPenalties() {
        Fixture fixture = fixture();
        fixture.penalties.save(new Penalty("pen-1", "pat-1", "app-a", LocalDateTime.of(2026, 6, 1, 10, 0), "Cancelacion tardia"));
        fixture.penalties.save(new Penalty("pen-2", "pat-1", "app-b", LocalDateTime.of(2026, 6, 2, 10, 0), "Cancelacion tardia"));
        fixture.penalties.save(new Penalty("pen-3", "pat-1", "app-c", LocalDateTime.of(2026, 6, 3, 10, 0), "Cancelacion tardia"));

        assertDomainError(() -> fixture.useCase.execute(new ReserveAppointmentCommand("pat-1", "doc-1", SLOT)), DomainErrorCode.PATIENT_BLOCKED_BY_PENALTIES);
    }

    @Test
    void rejectsDoctorSlotConflict() {
        Fixture fixture = fixture();
        fixture.appointments.save(Appointment.scheduled("existing", "other-patient", "doc-1", SLOT, LocalDateTime.of(2026, 6, 20, 9, 0)));

        assertDomainError(() -> fixture.useCase.execute(new ReserveAppointmentCommand("pat-1", "doc-1", SLOT)), DomainErrorCode.DOCTOR_SLOT_CONFLICT);
    }

    @Test
    void rejectsPatientSlotConflict() {
        Fixture fixture = fixture();
        fixture.doctors.save(new Doctor("doc-2", "Dr. Carlos Ruiz", "Pediatria", null, null));
        fixture.appointments.save(Appointment.scheduled("existing", "pat-1", "doc-2", SLOT, LocalDateTime.of(2026, 6, 20, 9, 0)));

        assertDomainError(() -> fixture.useCase.execute(new ReserveAppointmentCommand("pat-1", "doc-1", SLOT)), DomainErrorCode.PATIENT_SLOT_CONFLICT);
    }

    private static Fixture fixture() {
        InMemoryDoctorRepository doctors = new InMemoryDoctorRepository();
        InMemoryPatientRepository patients = new InMemoryPatientRepository();
        InMemoryAppointmentRepository appointments = new InMemoryAppointmentRepository();
        InMemoryPenaltyRepository penalties = new InMemoryPenaltyRepository();
        doctors.save(new Doctor("doc-1", "Dra. Maria Gonzalez", "Cardiologia", null, null));
        patients.save(Patient.create("pat-1", "Ana Perez", "1234567", "555-2001", "ana@medisalud.com", null, CLOCK));
        ReserveAppointmentUseCase useCase = new ReserveAppointmentUseCase(
                appointments,
                doctors,
                patients,
                () -> "app-1",
                new SchedulePolicy(date -> false),
                new AppointmentConflictPolicy(appointments),
                new PenaltyPolicy(penalties, CLOCK),
                CLOCK
        );
        return new Fixture(useCase, doctors, appointments, penalties);
    }

    private static void assertDomainError(Runnable action, String code) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(DomainException.class,
                        error -> assertThat(error.code()).isEqualTo(code));
    }

    private record Fixture(
            ReserveAppointmentUseCase useCase,
            InMemoryDoctorRepository doctors,
            InMemoryAppointmentRepository appointments,
            InMemoryPenaltyRepository penalties
    ) {
    }
}