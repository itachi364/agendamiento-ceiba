package com.ceiba.agendamiento.application.usecase;

import com.ceiba.agendamiento.domain.exception.DomainErrorCode;
import com.ceiba.agendamiento.domain.exception.DomainException;
import com.ceiba.agendamiento.domain.model.Appointment;
import com.ceiba.agendamiento.domain.model.Doctor;
import com.ceiba.agendamiento.domain.policy.SchedulePolicy;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GetDoctorAvailabilityUseCaseTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 6, 22);
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 6, 20, 10, 0);

    @Test
    void returnsAvailableSlotsExcludingOccupiedAppointments() {
        InMemoryDoctorRepository doctors = new InMemoryDoctorRepository();
        InMemoryAppointmentRepository appointments = new InMemoryAppointmentRepository();
        doctors.save(new Doctor("doc-1", "Dra. Maria Gonzalez", "Cardiologia", null, null));
        appointments.save(Appointment.scheduled("app-1", "pat-1", "doc-1", MONDAY.atTime(8, 30), NOW));
        GetDoctorAvailabilityUseCase useCase = new GetDoctorAvailabilityUseCase(doctors, appointments, new SchedulePolicy(date -> false));

        var slots = useCase.execute(new DoctorAvailabilityQuery("doc-1", MONDAY, MONDAY));

        assertThat(slots).hasSize(19)
                .contains(MONDAY.atTime(8, 0), MONDAY.atTime(17, 30))
                .doesNotContain(MONDAY.atTime(8, 30));
    }

    @Test
    void rejectsNullQuery() {
        assertThatNullPointerException().isThrownBy(() -> useCaseWithDoctor().execute(null));
    }

    @Test
    void rejectsNullDoctorId() {
        assertDoctorNotFound(() -> useCaseWithDoctor().execute(new DoctorAvailabilityQuery(null, MONDAY, MONDAY)));
    }

    @Test
    void rejectsBlankDoctorId() {
        assertDoctorNotFound(() -> useCaseWithDoctor().execute(new DoctorAvailabilityQuery(" ", MONDAY, MONDAY)));
    }

    @Test
    void rejectsMissingDoctor() {
        assertDoctorNotFound(() -> useCaseWithDoctor().execute(new DoctorAvailabilityQuery("missing", MONDAY, MONDAY)));
    }

    @Test
    void rejectsNullStartDateAfterFindingDoctor() {
        assertThatThrownBy(() -> useCaseWithDoctor().execute(new DoctorAvailabilityQuery("doc-1", null, MONDAY)))
                .isInstanceOf(DomainException.class);
    }

    @Test
    void rejectsNullEndDateAfterFindingDoctor() {
        assertThatThrownBy(() -> useCaseWithDoctor().execute(new DoctorAvailabilityQuery("doc-1", MONDAY, null)))
                .isInstanceOf(DomainException.class);
    }

    private static GetDoctorAvailabilityUseCase useCaseWithDoctor() {
        InMemoryDoctorRepository doctors = new InMemoryDoctorRepository();
        doctors.save(new Doctor("doc-1", "Dra. Maria Gonzalez", "Cardiologia", null, null));
        return new GetDoctorAvailabilityUseCase(doctors, new InMemoryAppointmentRepository(), new SchedulePolicy(date -> false));
    }

    private static void assertDoctorNotFound(Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(DomainException.class,
                        error -> assertThat(error.code()).isEqualTo(DomainErrorCode.DOCTOR_NOT_FOUND));
    }
}