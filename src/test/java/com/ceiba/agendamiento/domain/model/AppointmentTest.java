package com.ceiba.agendamiento.domain.model;

import com.ceiba.agendamiento.domain.exception.DomainErrorCode;
import com.ceiba.agendamiento.domain.exception.DomainException;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AppointmentTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 6, 20, 10, 0);
    private static final LocalDateTime SLOT = LocalDateTime.of(2026, 6, 22, 8, 0);

    @Test
    void createsScheduledAppointment() {
        Appointment appointment = Appointment.scheduled("app-1", "pat-1", "doc-1", SLOT, NOW);

        assertThat(appointment.status()).isEqualTo(AppointmentStatus.PROGRAMADA);
        assertThat(appointment.cancelledAt()).isNull();
        assertThat(appointment.createdAt()).isEqualTo(NOW);
        assertThat(appointment.updatedAt()).isEqualTo(NOW);
    }

    @Test
    void cancelsScheduledAppointment() {
        LocalDateTime cancelledAt = LocalDateTime.of(2026, 6, 21, 8, 0);
        Appointment cancelled = Appointment.scheduled("app-1", "pat-1", "doc-1", SLOT, NOW).cancel(cancelledAt);

        assertThat(cancelled.status()).isEqualTo(AppointmentStatus.CANCELADA);
        assertThat(cancelled.cancelledAt()).isEqualTo(cancelledAt);
        assertThat(cancelled.updatedAt()).isEqualTo(cancelledAt);
    }

    @Test
    void rejectsCancelWithoutCancellationTime() {
        assertInvalidAppointment(() -> Appointment.scheduled("app-1", "pat-1", "doc-1", SLOT, NOW).cancel(null));
    }

    @Test
    void rejectsAlreadyCancelledAppointment() {
        Appointment cancelled = Appointment.scheduled("app-1", "pat-1", "doc-1", SLOT, NOW).cancel(NOW.plusHours(1));

        assertThatThrownBy(() -> cancelled.cancel(NOW.plusHours(2)))
                .isInstanceOfSatisfying(DomainException.class,
                        error -> assertThat(error.code()).isEqualTo(DomainErrorCode.APPOINTMENT_ALREADY_CANCELLED));
    }

    @Test
    void rejectsNullId() {
        assertInvalidAppointment(() -> Appointment.scheduled(null, "pat-1", "doc-1", SLOT, NOW));
    }

    @Test
    void rejectsBlankId() {
        assertInvalidAppointment(() -> Appointment.scheduled(" ", "pat-1", "doc-1", SLOT, NOW));
    }

    @Test
    void rejectsBlankPatientId() {
        assertInvalidAppointment(() -> Appointment.scheduled("app-1", " ", "doc-1", SLOT, NOW));
    }

    @Test
    void rejectsBlankDoctorId() {
        assertInvalidAppointment(() -> Appointment.scheduled("app-1", "pat-1", " ", SLOT, NOW));
    }

    @Test
    void rejectsNullScheduledAt() {
        assertInvalidAppointment(() -> Appointment.scheduled("app-1", "pat-1", "doc-1", null, NOW));
    }

    @Test
    void rejectsNullStatus() {
        assertInvalidAppointment(() -> new Appointment("app-1", "pat-1", "doc-1", SLOT, null, null, NOW, NOW));
    }

    @Test
    void rejectsNullCreatedAt() {
        assertInvalidAppointment(() -> new Appointment("app-1", "pat-1", "doc-1", SLOT, AppointmentStatus.PROGRAMADA, null, null, NOW));
    }

    @Test
    void rejectsNullUpdatedAt() {
        assertInvalidAppointment(() -> new Appointment("app-1", "pat-1", "doc-1", SLOT, AppointmentStatus.PROGRAMADA, null, NOW, null));
    }

    @Test
    void rejectsCancelledAppointmentWithoutCancelledAt() {
        assertInvalidAppointment(() -> new Appointment("app-1", "pat-1", "doc-1", SLOT, AppointmentStatus.CANCELADA, null, NOW, NOW));
    }

    @Test
    void rejectsProgrammedAppointmentWithCancelledAt() {
        assertInvalidAppointment(() -> new Appointment("app-1", "pat-1", "doc-1", SLOT, AppointmentStatus.PROGRAMADA, NOW, NOW, NOW));
    }

    private static void assertInvalidAppointment(Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(DomainException.class,
                        error -> assertThat(error.code()).isEqualTo(DomainErrorCode.INVALID_APPOINTMENT));
    }
}