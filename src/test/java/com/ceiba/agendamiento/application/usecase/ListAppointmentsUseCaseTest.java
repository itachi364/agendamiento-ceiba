package com.ceiba.agendamiento.application.usecase;

import com.ceiba.agendamiento.domain.model.Appointment;
import com.ceiba.agendamiento.domain.model.AppointmentStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class ListAppointmentsUseCaseTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 6, 20, 10, 0);

    @Test
    void listsAppointmentsByCriteria() {
        InMemoryAppointmentRepository repository = new InMemoryAppointmentRepository();
        Appointment expected = Appointment.scheduled("app-1", "pat-1", "doc-1", LocalDateTime.of(2026, 6, 22, 8, 0), NOW);
        Appointment otherDoctor = Appointment.scheduled("app-2", "pat-1", "doc-2", LocalDateTime.of(2026, 6, 22, 8, 0), NOW);
        Appointment otherPatient = Appointment.scheduled("app-3", "pat-2", "doc-1", LocalDateTime.of(2026, 6, 23, 8, 0), NOW);
        Appointment cancelled = Appointment.scheduled("app-4", "pat-1", "doc-1", LocalDateTime.of(2026, 6, 24, 8, 0), NOW)
                .cancel(LocalDateTime.of(2026, 6, 20, 11, 0));
        repository.save(expected);
        repository.save(otherDoctor);
        repository.save(otherPatient);
        repository.save(cancelled);

        var result = new ListAppointmentsUseCase(repository).execute(new ListAppointmentsQuery(
                "doc-1", "pat-1", AppointmentStatus.PROGRAMADA,
                LocalDateTime.of(2026, 6, 22, 0, 0), LocalDateTime.of(2026, 6, 22, 23, 59)));

        assertThat(result).containsExactly(expected);
    }

    @Test
    void rejectsNullQuery() {
        assertThatNullPointerException().isThrownBy(() -> new ListAppointmentsUseCase(new InMemoryAppointmentRepository()).execute(null));
    }
}