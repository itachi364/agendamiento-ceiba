package com.ceiba.agendamiento.application.usecase;

import com.ceiba.agendamiento.domain.exception.DomainErrorCode;
import com.ceiba.agendamiento.domain.exception.DomainException;
import com.ceiba.agendamiento.domain.model.Patient;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GetPatientUseCaseTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-06-20T10:00:00Z"), ZoneOffset.UTC);

    @Test
    void getsPatientById() {
        InMemoryPatientRepository repository = new InMemoryPatientRepository();
        Patient patient = Patient.create("pat-1", "Ana Perez", "1234567", "555-2001", "ana@medisalud.com", null, CLOCK);
        repository.save(patient);

        Patient found = new GetPatientUseCase(repository).execute("pat-1");

        assertThat(found).isEqualTo(patient);
    }

    @Test
    void rejectsNullId() {
        assertNotFound(() -> new GetPatientUseCase(new InMemoryPatientRepository()).execute(null));
    }

    @Test
    void rejectsBlankId() {
        assertNotFound(() -> new GetPatientUseCase(new InMemoryPatientRepository()).execute(" "));
    }

    @Test
    void rejectsUnknownId() {
        assertNotFound(() -> new GetPatientUseCase(new InMemoryPatientRepository()).execute("missing"));
    }

    private static void assertNotFound(Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(DomainException.class,
                        error -> assertThat(error.code()).isEqualTo(DomainErrorCode.PATIENT_NOT_FOUND));
    }
}