package com.ceiba.agendamiento.application.usecase;

import com.ceiba.agendamiento.application.service.AppointmentBookingValidator;
import com.ceiba.agendamiento.domain.exception.DomainErrorCode;
import com.ceiba.agendamiento.domain.exception.DomainException;
import com.ceiba.agendamiento.domain.model.Appointment;
import com.ceiba.agendamiento.domain.model.AppointmentStatus;
import com.ceiba.agendamiento.domain.model.Doctor;
import com.ceiba.agendamiento.domain.model.Patient;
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

class RescheduleAppointmentUseCaseTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-06-20T10:00:00Z"), ZoneOffset.UTC);
    private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 6, 19, 10, 0);
    private static final LocalDateTime OLD_SLOT = LocalDateTime.of(2026, 6, 22, 8, 0);
    private static final LocalDateTime NEW_SLOT = LocalDateTime.of(2026, 6, 22, 9, 0);

    @Test
    void reschedulesAppointmentByCancellingPreviousAndCreatingReplacement() {
        Fixture fixture = fixture(() -> "app-new");
        fixture.appointments.save(Appointment.scheduled("app-old", "pat-1", "doc-1", OLD_SLOT, CREATED_AT));

        Appointment replacement = fixture.useCase.execute(new RescheduleAppointmentCommand("app-old", NEW_SLOT));

        assertThat(replacement.id()).isEqualTo("app-new");
        assertThat(replacement.status()).isEqualTo(AppointmentStatus.PROGRAMADA);
        assertThat(replacement.scheduledAt()).isEqualTo(NEW_SLOT);
        assertThat(fixture.appointments.findById("app-old")).get()
                .extracting(Appointment::status)
                .isEqualTo(AppointmentStatus.CANCELADA);
        assertThat(fixture.appointments.all()).hasSize(2);
    }

    @Test
    void appliesPenaltyWhenPreviousAppointmentIsCancelledLateDuringReschedule() {
        Fixture fixture = fixture(new SequenceIds("pen-1", "app-new"));
        fixture.appointments.save(Appointment.scheduled("app-old", "pat-1", "doc-1", LocalDateTime.of(2026, 6, 20, 11, 0), CREATED_AT));

        fixture.useCase.execute(new RescheduleAppointmentCommand("app-old", LocalDateTime.of(2026, 6, 20, 12, 0)));

        assertThat(fixture.penalties.all()).hasSize(1);
        assertThat(fixture.penalties.all().getFirst().id()).isEqualTo("pen-1");
    }

    @Test
    void doesNotCancelPreviousAppointmentWhenNewSlotIsInvalid() {
        Fixture fixture = fixture(() -> "app-new");
        fixture.appointments.save(Appointment.scheduled("app-old", "pat-1", "doc-1", OLD_SLOT, CREATED_AT));

        assertDomainError(() -> fixture.useCase.execute(new RescheduleAppointmentCommand("app-old", NEW_SLOT.withMinute(15))),
                DomainErrorCode.INVALID_SCHEDULE_SLOT);

        assertThat(fixture.appointments.findById("app-old")).get()
                .extracting(Appointment::status)
                .isEqualTo(AppointmentStatus.PROGRAMADA);
        assertThat(fixture.appointments.all()).hasSize(1);
    }

    @Test
    void doesNotCancelPreviousAppointmentWhenDoctorHasConflict() {
        Fixture fixture = fixture(() -> "app-new");
        fixture.appointments.save(Appointment.scheduled("app-old", "pat-1", "doc-1", OLD_SLOT, CREATED_AT));
        fixture.appointments.save(Appointment.scheduled("other", "pat-2", "doc-1", NEW_SLOT, CREATED_AT));

        assertDomainError(() -> fixture.useCase.execute(new RescheduleAppointmentCommand("app-old", NEW_SLOT)),
                DomainErrorCode.DOCTOR_SLOT_CONFLICT);

        assertThat(fixture.appointments.findById("app-old")).get()
                .extracting(Appointment::status)
                .isEqualTo(AppointmentStatus.PROGRAMADA);
        assertThat(fixture.appointments.all()).hasSize(2);
    }

    @Test
    void rejectsNullCommand() {
        assertThatNullPointerException().isThrownBy(() -> fixture(() -> "app-new").useCase.execute(null));
    }

    @Test
    void rejectsNullAppointmentId() {
        assertDomainError(() -> fixture(() -> "app-new").useCase.execute(new RescheduleAppointmentCommand(null, NEW_SLOT)),
                DomainErrorCode.APPOINTMENT_NOT_FOUND);
    }

    @Test
    void rejectsBlankAppointmentId() {
        assertDomainError(() -> fixture(() -> "app-new").useCase.execute(new RescheduleAppointmentCommand(" ", NEW_SLOT)),
                DomainErrorCode.APPOINTMENT_NOT_FOUND);
    }

    @Test
    void rejectsMissingAppointment() {
        assertDomainError(() -> fixture(() -> "app-new").useCase.execute(new RescheduleAppointmentCommand("missing", NEW_SLOT)),
                DomainErrorCode.APPOINTMENT_NOT_FOUND);
    }

    private static Fixture fixture(com.ceiba.agendamiento.domain.port.IdGeneratorPort idGenerator) {
        InMemoryDoctorRepository doctors = new InMemoryDoctorRepository();
        InMemoryPatientRepository patients = new InMemoryPatientRepository();
        InMemoryAppointmentRepository appointments = new InMemoryAppointmentRepository();
        InMemoryPenaltyRepository penalties = new InMemoryPenaltyRepository();
        doctors.save(new Doctor("doc-1", "Dra. Maria Gonzalez", "Cardiologia", null, null));
        patients.save(Patient.create("pat-1", "Ana Perez", "1234567", "555-2001", "ana@medisalud.com", null, CLOCK));
        patients.save(Patient.create("pat-2", "Luis Perez", "7654321", "555-2002", "luis@medisalud.com", null, CLOCK));
        AppointmentBookingValidator bookingValidator = new AppointmentBookingValidator(
                doctors,
                patients,
                new SchedulePolicy(date -> false),
                new AppointmentConflictPolicy(appointments),
                new PenaltyPolicy(penalties, CLOCK)
        );
        CancelAppointmentUseCase cancelUseCase = new CancelAppointmentUseCase(appointments, penalties, idGenerator, CLOCK);
        RescheduleAppointmentUseCase useCase = new RescheduleAppointmentUseCase(appointments, cancelUseCase, bookingValidator, idGenerator, CLOCK);
        return new Fixture(useCase, appointments, penalties);
    }

    private static void assertDomainError(Runnable action, String code) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(DomainException.class,
                        error -> assertThat(error.code()).isEqualTo(code));
    }

    private record Fixture(RescheduleAppointmentUseCase useCase,
                           InMemoryAppointmentRepository appointments,
                           InMemoryPenaltyRepository penalties) {
    }

    private static final class SequenceIds implements com.ceiba.agendamiento.domain.port.IdGeneratorPort {
        private final String[] ids;
        private int index;

        private SequenceIds(String... ids) {
            this.ids = ids;
        }

        @Override
        public String newId() {
            return ids[index++];
        }
    }
}
