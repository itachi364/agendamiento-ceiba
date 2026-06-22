package com.ceiba.agendamiento.domain.model;

import com.ceiba.agendamiento.domain.exception.DomainErrorCode;
import com.ceiba.agendamiento.domain.exception.DomainException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DoctorTest {

    @Test
    void createsDoctorWithRequiredAndOptionalFields() {
        Doctor doctor = new Doctor("doc-1", "Dra. Maria Gonzalez", "Cardiologia", "555-1001", "maria@medisalud.com");

        assertThat(doctor.id()).isEqualTo("doc-1");
        assertThat(doctor.phone()).isEqualTo("555-1001");
        assertThat(doctor.email()).isEqualTo("maria@medisalud.com");
    }

    @Test
    void createsDoctorWithoutOptionalPhoneAndEmail() {
        Doctor doctor = new Doctor("doc-1", "Dra. Maria Gonzalez", "Cardiologia", null, null);

        assertThat(doctor.phone()).isNull();
        assertThat(doctor.email()).isNull();
    }

    @Test
    void createsDoctorWithBlankOptionalPhoneAndEmail() {
        Doctor doctor = new Doctor("doc-1", "Dra. Maria Gonzalez", "Cardiologia", " ", " ");

        assertThat(doctor.phone()).isBlank();
        assertThat(doctor.email()).isBlank();
    }

    @Test
    void rejectsNullId() {
        assertDomainError(() -> new Doctor(null, "Dra. Maria Gonzalez", "Cardiologia", null, null));
    }

    @Test
    void rejectsBlankId() {
        assertDomainError(() -> new Doctor(" ", "Dra. Maria Gonzalez", "Cardiologia", null, null));
    }

    @Test
    void rejectsShortName() {
        assertDomainError(() -> new Doctor("doc-1", "Dr", "Cardiologia", null, null));
    }

    @Test
    void rejectsLongName() {
        assertDomainError(() -> new Doctor("doc-1", "A".repeat(101), "Cardiologia", null, null));
    }

    @Test
    void rejectsBlankSpecialty() {
        assertDomainError(() -> new Doctor("doc-1", "Dra. Maria Gonzalez", " ", null, null));
    }

    @Test
    void rejectsShortPhone() {
        assertDomainError(() -> new Doctor("doc-1", "Dra. Maria Gonzalez", "Cardiologia", "555-1", null));
    }

    @Test
    void rejectsInvalidEmail() {
        assertDomainError(() -> new Doctor("doc-1", "Dra. Maria Gonzalez", "Cardiologia", null, "maria"));
    }

    private static void assertDomainError(Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(DomainException.class,
                        error -> assertThat(error.code()).isEqualTo(DomainErrorCode.INVALID_DOCTOR));
    }
}