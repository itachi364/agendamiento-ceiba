package com.ceiba.agendamiento.application.usecase;

import com.ceiba.agendamiento.domain.exception.DomainErrorCode;
import com.ceiba.agendamiento.domain.exception.DomainException;
import com.ceiba.agendamiento.domain.model.Appointment;
import com.ceiba.agendamiento.domain.model.AppointmentStatus;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CancelAppointmentUseCaseTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-06-20T10:00:00Z"), ZoneOffset.UTC);
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 6, 20, 10, 0);

    @Test
    void cancelsAppointmentWithoutPenaltyWhenCancellationHasAtLeastTwoHoursNotice() {
        Fixture fixture = fixture();
        fixture.appointments.save(Appointment.scheduled("app-1", "pat-1", "doc-1", NOW.plusHours(2), NOW.minusDays(1)));

        Appointment cancelled = fixture.useCase.execute("app-1");

        assertThat(cancelled.status()).isEqualTo(AppointmentStatus.CANCELADA);
        assertThat(cancelled.cancelledAt()).isEqualTo(NOW);
        assertThat(fixture.penalties.all()).isEmpty();
    }

    @Test
    void createsPenaltyWhenCancellationHasLessThanTwoHoursNotice() {
        Fixture fixture = fixture();
        fixture.appointments.save(Appointment.scheduled("app-1", "pat-1", "doc-1", NOW.plusHours(1), NOW.minusDays(1)));

        fixture.useCase.execute("app-1");

        assertThat(fixture.penalties.all()).hasSize(1);
        assertThat(fixture.penalties.all().getFirst().appointmentId()).isEqualTo("app-1");
        assertThat(fixture.penalties.all().getFirst().reason()).isEqualTo("Cancelacion tardia");
    }

    @Test
    void rejectsNullAppointmentId() {
        assertDomainError(() -> fixture().useCase.execute(null), DomainErrorCode.APPOINTMENT_NOT_FOUND);
    }

    @Test
    void rejectsBlankAppointmentId() {
        assertDomainError(() -> fixture().useCase.execute(" "), DomainErrorCode.APPOINTMENT_NOT_FOUND);
    }

    @Test
    void rejectsMissingAppointment() {
        assertDomainError(() -> fixture().useCase.execute("missing"), DomainErrorCode.APPOINTMENT_NOT_FOUND);
    }

    @Test
    void rejectsAlreadyCancelledAppointment() {
        Fixture fixture = fixture();
        Appointment cancelled = Appointment.scheduled("app-1", "pat-1", "doc-1", NOW.plusHours(1), NOW.minusDays(1)).cancel(NOW.minusMinutes(10));
        fixture.appointments.save(cancelled);

        assertDomainError(() -> fixture.useCase.execute("app-1"), DomainErrorCode.APPOINTMENT_ALREADY_CANCELLED);
    }

    private static Fixture fixture() {
        InMemoryAppointmentRepository appointments = new InMemoryAppointmentRepository();
        InMemoryPenaltyRepository penalties = new InMemoryPenaltyRepository();
        CancelAppointmentUseCase useCase = new CancelAppointmentUseCase(appointments, penalties, () -> "pen-1", CLOCK);
        return new Fixture(useCase, appointments, penalties);
    }

    private static void assertDomainError(Runnable action, String code) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(DomainException.class,
                        error -> assertThat(error.code()).isEqualTo(code));
    }

    private record Fixture(CancelAppointmentUseCase useCase,
                           InMemoryAppointmentRepository appointments,
                           InMemoryPenaltyRepository penalties) {
    }
}
