package com.ceiba.agendamiento.application.usecase;

import com.ceiba.agendamiento.domain.exception.DomainErrorCode;
import com.ceiba.agendamiento.domain.exception.DomainException;
import com.ceiba.agendamiento.domain.model.Appointment;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GetAppointmentUseCaseTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 6, 20, 10, 0);
    private static final LocalDateTime SLOT = LocalDateTime.of(2026, 6, 22, 8, 0);

    @Test
    void getsAppointmentById() {
        InMemoryAppointmentRepository repository = new InMemoryAppointmentRepository();
        Appointment appointment = Appointment.scheduled("app-1", "pat-1", "doc-1", SLOT, NOW);
        repository.save(appointment);

        assertThat(new GetAppointmentUseCase(repository).execute("app-1")).isEqualTo(appointment);
    }

    @Test
    void rejectsNullId() {
        assertNotFound(() -> new GetAppointmentUseCase(new InMemoryAppointmentRepository()).execute(null));
    }

    @Test
    void rejectsBlankId() {
        assertNotFound(() -> new GetAppointmentUseCase(new InMemoryAppointmentRepository()).execute(" "));
    }

    @Test
    void rejectsUnknownId() {
        assertNotFound(() -> new GetAppointmentUseCase(new InMemoryAppointmentRepository()).execute("missing"));
    }

    private static void assertNotFound(Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(DomainException.class,
                        error -> assertThat(error.code()).isEqualTo(DomainErrorCode.APPOINTMENT_NOT_FOUND));
    }
}