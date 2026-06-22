package com.ceiba.agendamiento.domain.model;

import com.ceiba.agendamiento.domain.exception.DomainErrorCode;
import com.ceiba.agendamiento.domain.exception.DomainException;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Objects;
import java.util.regex.Pattern;

public record Patient(
        String id,
        String fullName,
        String identityDocument,
        String phone,
        String email,
        LocalDate birthDate
) {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    public Patient {
        requireText(id, "El id del paciente es obligatorio.");
        requireLength(fullName, 3, 100, "El nombre del paciente debe tener entre 3 y 100 caracteres.");
        requireLength(identityDocument, 7, Integer.MAX_VALUE, "El documento del paciente debe tener minimo 7 caracteres.");
        requirePhone(phone);
        requireEmail(email);
    }

    public static Patient create(String id, String fullName, String identityDocument, String phone, String email,
                                 LocalDate birthDate, Clock clock) {
        Objects.requireNonNull(clock, "clock es obligatorio.");
        if (birthDate != null && birthDate.isAfter(LocalDate.now(clock))) {
            throw new DomainException(DomainErrorCode.INVALID_PATIENT, "La fecha de nacimiento no puede ser futura.");
        }
        return new Patient(id, fullName, identityDocument, phone, email, birthDate);
    }

    private static void requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new DomainException(DomainErrorCode.INVALID_PATIENT, message);
        }
    }

    private static void requireLength(String value, int min, int max, String message) {
        requireText(value, message);
        int length = value.trim().length();
        if (length < min || length > max) {
            throw new DomainException(DomainErrorCode.INVALID_PATIENT, message);
        }
    }

    private static void requirePhone(String value) {
        requireText(value, "El telefono del paciente es obligatorio.");
        if (digits(value) < 7) {
            throw new DomainException(DomainErrorCode.INVALID_PATIENT, "El telefono del paciente debe tener minimo 7 digitos.");
        }
    }

    private static void requireEmail(String value) {
        requireText(value, "El email del paciente es obligatorio.");
        if (!EMAIL_PATTERN.matcher(value).matches()) {
            throw new DomainException(DomainErrorCode.INVALID_PATIENT, "El email del paciente debe tener formato valido.");
        }
    }

    private static long digits(String value) {
        return Objects.requireNonNull(value).chars().filter(Character::isDigit).count();
    }
}