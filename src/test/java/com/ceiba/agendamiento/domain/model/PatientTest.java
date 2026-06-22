package com.ceiba.agendamiento.domain.model;

import com.ceiba.agendamiento.domain.exception.DomainErrorCode;
import com.ceiba.agendamiento.domain.exception.DomainException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PatientTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-06-20T10:00:00Z"), ZoneOffset.UTC);

    @Test
    void createsPatientWithBirthDate() {
        Patient patient = Patient.create("pat-1", "Ana Perez", "1234567", "555-2001", "ana@medisalud.com",
                LocalDate.of(1990, 1, 1), CLOCK);

        assertThat(patient.identityDocument()).isEqualTo("1234567");
        assertThat(patient.birthDate()).isEqualTo(LocalDate.of(1990, 1, 1));
    }

    @Test
    void createsPatientWithoutBirthDate() {
        Patient patient = Patient.create("pat-1", "Ana Perez", "1234567", "555-2001", "ana@medisalud.com",
                null, CLOCK);

        assertThat(patient.birthDate()).isNull();
    }

    @Test
    void rejectsFutureBirthDate() {
        assertDomainError(() -> Patient.create("pat-1", "Ana Perez", "1234567", "555-2001", "ana@medisalud.com",
                LocalDate.of(2026, 6, 21), CLOCK));
    }

    @Test
    void rejectsNullClock() {
        assertThatNullPointerException()
                .isThrownBy(() -> Patient.create("pat-1", "Ana Perez", "1234567", "555-2001", "ana@medisalud.com",
                        null, null));
    }

    @Test
    void rejectsNullId() {
        assertDomainError(() -> new Patient(null, "Ana Perez", "1234567", "555-2001", "ana@medisalud.com", null));
    }

    @Test
    void rejectsBlankId() {
        assertDomainError(() -> new Patient(" ", "Ana Perez", "1234567", "555-2001", "ana@medisalud.com", null));
    }

    @Test
    void rejectsShortName() {
        assertDomainError(() -> new Patient("pat-1", "An", "1234567", "555-2001", "ana@medisalud.com", null));
    }

    @Test
    void rejectsLongName() {
        assertDomainError(() -> new Patient("pat-1", "A".repeat(101), "1234567", "555-2001", "ana@medisalud.com", null));
    }

    @Test
    void rejectsShortDocument() {
        assertDomainError(() -> new Patient("pat-1", "Ana Perez", "123456", "555-2001", "ana@medisalud.com", null));
    }

    @Test
    void rejectsNullPhone() {
        assertDomainError(() -> new Patient("pat-1", "Ana Perez", "1234567", null, "ana@medisalud.com", null));
    }

    @Test
    void rejectsBlankPhone() {
        assertDomainError(() -> new Patient("pat-1", "Ana Perez", "1234567", " ", "ana@medisalud.com", null));
    }

    @Test
    void rejectsShortPhone() {
        assertDomainError(() -> new Patient("pat-1", "Ana Perez", "1234567", "555-2", "ana@medisalud.com", null));
    }

    @Test
    void rejectsBlankEmail() {
        assertDomainError(() -> new Patient("pat-1", "Ana Perez", "1234567", "555-2001", " ", null));
    }

    @Test
    void rejectsInvalidEmail() {
        assertDomainError(() -> new Patient("pat-1", "Ana Perez", "1234567", "555-2001", "ana", null));
    }

    private static void assertDomainError(Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(DomainException.class,
                        error -> assertThat(error.code()).isEqualTo(DomainErrorCode.INVALID_PATIENT));
    }
}