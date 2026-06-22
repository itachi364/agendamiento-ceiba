package com.ceiba.agendamiento.application.usecase;

import com.ceiba.agendamiento.domain.exception.DomainErrorCode;
import com.ceiba.agendamiento.domain.exception.DomainException;
import com.ceiba.agendamiento.domain.model.Doctor;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GetDoctorUseCaseTest {

    @Test
    void getsDoctorById() {
        InMemoryDoctorRepository repository = new InMemoryDoctorRepository();
        Doctor doctor = new Doctor("doc-1", "Dra. Maria Gonzalez", "Cardiologia", null, null);
        repository.save(doctor);

        Doctor found = new GetDoctorUseCase(repository).execute("doc-1");

        assertThat(found).isEqualTo(doctor);
    }

    @Test
    void rejectsNullId() {
        assertNotFound(() -> new GetDoctorUseCase(new InMemoryDoctorRepository()).execute(null));
    }

    @Test
    void rejectsBlankId() {
        assertNotFound(() -> new GetDoctorUseCase(new InMemoryDoctorRepository()).execute(" "));
    }

    @Test
    void rejectsUnknownId() {
        assertNotFound(() -> new GetDoctorUseCase(new InMemoryDoctorRepository()).execute("missing"));
    }

    private static void assertNotFound(Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(DomainException.class,
                        error -> assertThat(error.code()).isEqualTo(DomainErrorCode.DOCTOR_NOT_FOUND));
    }
}