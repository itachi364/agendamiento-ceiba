package com.ceiba.agendamiento.application.usecase;

import com.ceiba.agendamiento.domain.exception.DomainErrorCode;
import com.ceiba.agendamiento.domain.exception.DomainException;
import com.ceiba.agendamiento.domain.model.Patient;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RegisterPatientUseCaseTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-06-20T10:00:00Z"), ZoneOffset.UTC);

    @Test
    void registersPatientWithGeneratedId() {
        InMemoryPatientRepository repository = new InMemoryPatientRepository();
        RegisterPatientUseCase useCase = new RegisterPatientUseCase(repository, () -> "pat-1", CLOCK);

        Patient patient = useCase.execute(new RegisterPatientCommand("Ana Perez", "1234567", "555-2001", "ana@medisalud.com", null));

        assertThat(patient.id()).isEqualTo("pat-1");
        assertThat(repository.findById("pat-1")).contains(patient);
        assertThat(repository.findByIdentityDocument("1234567")).contains(patient);
    }

    @Test
    void rejectsDuplicateIdentityDocument() {
        InMemoryPatientRepository repository = new InMemoryPatientRepository();
        repository.save(Patient.create("pat-1", "Ana Perez", "1234567", "555-2001", "ana@medisalud.com", null, CLOCK));
        RegisterPatientUseCase useCase = new RegisterPatientUseCase(repository, () -> "pat-2", CLOCK);

        assertThatThrownBy(() -> useCase.execute(new RegisterPatientCommand("Luis Perez", "1234567", "555-2002", "luis@medisalud.com", null)))
                .isInstanceOfSatisfying(DomainException.class,
                        error -> assertThat(error.code()).isEqualTo(DomainErrorCode.DUPLICATE_PATIENT_DOCUMENT));
    }

    @Test
    void rejectsNullCommand() {
        RegisterPatientUseCase useCase = new RegisterPatientUseCase(new InMemoryPatientRepository(), () -> "pat-1", CLOCK);

        assertThatNullPointerException().isThrownBy(() -> useCase.execute(null));
    }

    @Test
    void propagatesInvalidPatientValidation() {
        RegisterPatientUseCase useCase = new RegisterPatientUseCase(new InMemoryPatientRepository(), () -> "pat-1", CLOCK);

        assertThatThrownBy(() -> useCase.execute(new RegisterPatientCommand("Ana Perez", "1234567", "555-2001", "ana@medisalud.com", LocalDate.of(2026, 6, 21))))
                .isInstanceOfSatisfying(DomainException.class,
                        error -> assertThat(error.code()).isEqualTo(DomainErrorCode.INVALID_PATIENT));
    }
}