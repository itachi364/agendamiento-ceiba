package com.ceiba.agendamiento.application.usecase;

import com.ceiba.agendamiento.application.service.AppointmentBookingValidator;
import com.ceiba.agendamiento.application.service.IdempotencyService;
import com.ceiba.agendamiento.domain.exception.DomainErrorCode;
import com.ceiba.agendamiento.domain.exception.DomainException;
import com.ceiba.agendamiento.domain.model.Appointment;
import com.ceiba.agendamiento.domain.model.AppointmentStatus;
import com.ceiba.agendamiento.domain.model.Doctor;
import com.ceiba.agendamiento.domain.model.Patient;
import com.ceiba.agendamiento.domain.policy.AppointmentConflictPolicy;
import com.ceiba.agendamiento.domain.policy.PenaltyPolicy;
import com.ceiba.agendamiento.domain.policy.SchedulePolicy;
import com.ceiba.agendamiento.domain.port.IdGeneratorPort;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class IdempotentAppointmentUseCaseTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-06-20T10:00:00Z"), ZoneOffset.UTC);
    private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 6, 19, 10, 0);
    private static final LocalDateTime SLOT = LocalDateTime.of(2026, 6, 22, 8, 0);
    private static final LocalDateTime NEW_SLOT = LocalDateTime.of(2026, 6, 22, 9, 0);

    @Test
    void reserveReturnsSameAppointmentWhenRetriedWithSameKeyAndPayload() {
        Fixture fixture = fixture(new SequenceIds("app-1", "app-2"));
        ReserveAppointmentCommand command = new ReserveAppointmentCommand("pat-1", "doc-1", SLOT);

        Appointment first = fixture.idempotentUseCase.reserve("key-1", command);
        Appointment retry = fixture.idempotentUseCase.reserve("key-1", command);

        assertThat(retry).isEqualTo(first);
        assertThat(fixture.appointments.all()).hasSize(1);
    }

    @Test
    void reserveRejectsSameKeyWithDifferentPayload() {
        Fixture fixture = fixture(new SequenceIds("app-1", "app-2"));
        fixture.idempotentUseCase.reserve("key-1", new ReserveAppointmentCommand("pat-1", "doc-1", SLOT));

        assertDomainError(() -> fixture.idempotentUseCase.reserve("key-1", new ReserveAppointmentCommand("pat-1", "doc-1", NEW_SLOT)),
                DomainErrorCode.IDEMPOTENCY_PAYLOAD_CONFLICT);
        assertThat(fixture.appointments.all()).hasSize(1);
    }

    @Test
    void cancelReturnsSameAppointmentAndDoesNotDuplicatePenaltyWhenRetried() {
        Fixture fixture = fixture(new SequenceIds("pen-1", "pen-2"));
        fixture.appointments.save(Appointment.scheduled("app-1", "pat-1", "doc-1", LocalDateTime.of(2026, 6, 20, 11, 0), CREATED_AT));

        Appointment first = fixture.idempotentUseCase.cancel("key-1", "app-1");
        Appointment retry = fixture.idempotentUseCase.cancel("key-1", "app-1");

        assertThat(retry).isEqualTo(first);
        assertThat(fixture.penalties.all()).hasSize(1);
        assertThat(fixture.appointments.all()).hasSize(1);
    }

    @Test
    void rescheduleReturnsSameReplacementAndDoesNotCreateAdditionalAppointmentsWhenRetried() {
        Fixture fixture = fixture(new SequenceIds("app-new", "app-other"));
        fixture.appointments.save(Appointment.scheduled("app-old", "pat-1", "doc-1", SLOT, CREATED_AT));
        RescheduleAppointmentCommand command = new RescheduleAppointmentCommand("app-old", NEW_SLOT);

        Appointment first = fixture.idempotentUseCase.reschedule("key-1", command);
        Appointment retry = fixture.idempotentUseCase.reschedule("key-1", command);

        assertThat(retry).isEqualTo(first);
        assertThat(fixture.appointments.all()).hasSize(2);
        assertThat(fixture.appointments.findById("app-old")).get()
                .extracting(Appointment::status)
                .isEqualTo(AppointmentStatus.CANCELADA);
    }

    @Test
    void rejectsMissingCompletedAppointmentReferenceOnRetry() {
        Fixture fixture = fixture(new SequenceIds("app-1"));
        fixture.idempotencies.save(com.ceiba.agendamiento.domain.model.IdempotencyRecord
                .started("key-1", "CANCEL_APPOINTMENT", hashForCancel("missing"), CREATED_AT, CREATED_AT.plusDays(1))
                .complete("missing"));

        assertDomainError(() -> fixture.idempotentUseCase.cancel("key-1", "missing"), DomainErrorCode.APPOINTMENT_NOT_FOUND);
    }

    private static Fixture fixture(IdGeneratorPort idGenerator) {
        InMemoryDoctorRepository doctors = new InMemoryDoctorRepository();
        InMemoryPatientRepository patients = new InMemoryPatientRepository();
        InMemoryAppointmentRepository appointments = new InMemoryAppointmentRepository();
        InMemoryPenaltyRepository penalties = new InMemoryPenaltyRepository();
        InMemoryIdempotencyRepository idempotencies = new InMemoryIdempotencyRepository();
        doctors.save(new Doctor("doc-1", "Dra. Maria Gonzalez", "Cardiologia", null, null));
        patients.save(Patient.create("pat-1", "Ana Perez", "1234567", "555-2001", "ana@medisalud.com", null, CLOCK));
        AppointmentBookingValidator bookingValidator = new AppointmentBookingValidator(
                doctors,
                patients,
                new SchedulePolicy(date -> false),
                new AppointmentConflictPolicy(appointments),
                new PenaltyPolicy(penalties, CLOCK)
        );
        CancelAppointmentUseCase cancelUseCase = new CancelAppointmentUseCase(appointments, penalties, idGenerator, CLOCK);
        ReserveAppointmentUseCase reserveUseCase = new ReserveAppointmentUseCase(appointments, idGenerator, bookingValidator, CLOCK);
        RescheduleAppointmentUseCase rescheduleUseCase = new RescheduleAppointmentUseCase(appointments, cancelUseCase, bookingValidator, idGenerator, CLOCK);
        IdempotencyService idempotencyService = new IdempotencyService(idempotencies, CLOCK, Duration.ofDays(1));
        IdempotentAppointmentUseCase idempotentUseCase = new IdempotentAppointmentUseCase(
                idempotencyService,
                reserveUseCase,
                cancelUseCase,
                rescheduleUseCase,
                appointments
        );
        return new Fixture(idempotentUseCase, appointments, penalties, idempotencies);
    }

    private static String hashForCancel(String appointmentId) {
        try {
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
            return java.util.HexFormat.of().formatHex(digest.digest(("CANCEL_APPOINTMENT|" + appointmentId)
                    .getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static void assertDomainError(Runnable action, String code) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(DomainException.class,
                        error -> assertThat(error.code()).isEqualTo(code));
    }

    private record Fixture(IdempotentAppointmentUseCase idempotentUseCase,
                           InMemoryAppointmentRepository appointments,
                           InMemoryPenaltyRepository penalties,
                           InMemoryIdempotencyRepository idempotencies) {
    }

    private static final class SequenceIds implements IdGeneratorPort {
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
