package com.ceiba.agendamiento.application.usecase;

import com.ceiba.agendamiento.domain.exception.DomainErrorCode;
import com.ceiba.agendamiento.domain.exception.DomainException;
import com.ceiba.agendamiento.domain.model.Doctor;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RegisterDoctorUseCaseTest {

    @Test
    void registersDoctorWithGeneratedId() {
        InMemoryDoctorRepository repository = new InMemoryDoctorRepository();
        RegisterDoctorUseCase useCase = new RegisterDoctorUseCase(repository, () -> "doc-1");

        Doctor doctor = useCase.execute(new RegisterDoctorCommand("Dra. Maria Gonzalez", "Cardiologia", "555-1001", "maria@medisalud.com"));

        assertThat(doctor.id()).isEqualTo("doc-1");
        assertThat(repository.findById("doc-1")).contains(doctor);
    }

    @Test
    void rejectsNullCommand() {
        RegisterDoctorUseCase useCase = new RegisterDoctorUseCase(new InMemoryDoctorRepository(), () -> "doc-1");

        assertThatNullPointerException().isThrownBy(() -> useCase.execute(null));
    }

    @Test
    void propagatesInvalidDoctorValidation() {
        RegisterDoctorUseCase useCase = new RegisterDoctorUseCase(new InMemoryDoctorRepository(), () -> "doc-1");

        assertThatThrownBy(() -> useCase.execute(new RegisterDoctorCommand("Dr", "Cardiologia", null, null)))
                .isInstanceOfSatisfying(DomainException.class,
                        error -> assertThat(error.code()).isEqualTo(DomainErrorCode.INVALID_DOCTOR));
    }
}