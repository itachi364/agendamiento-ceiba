package com.ceiba.agendamiento.domain.model;

import com.ceiba.agendamiento.domain.exception.DomainErrorCode;
import com.ceiba.agendamiento.domain.exception.DomainException;

import java.util.Objects;
import java.util.regex.Pattern;

public record Doctor(
        String id,
        String fullName,
        String specialty,
        String phone,
        String email
) {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    public Doctor {
        requireText(id, "El id del medico es obligatorio.");
        requireLength(fullName, 3, 100, "El nombre del medico debe tener entre 3 y 100 caracteres.");
        requireText(specialty, "La especialidad del medico es obligatoria.");
        validateOptionalPhone(phone);
        validateOptionalEmail(email);
    }

    private static void requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new DomainException(DomainErrorCode.INVALID_DOCTOR, message);
        }
    }

    private static void requireLength(String value, int min, int max, String message) {
        requireText(value, message);
        int length = value.trim().length();
        if (length < min || length > max) {
            throw new DomainException(DomainErrorCode.INVALID_DOCTOR, message);
        }
    }

    private static void validateOptionalPhone(String value) {
        if (value != null && !value.isBlank() && digits(value) < 7) {
            throw new DomainException(DomainErrorCode.INVALID_DOCTOR, "El telefono del medico debe tener minimo 7 digitos.");
        }
    }

    private static void validateOptionalEmail(String value) {
        if (value != null && !value.isBlank() && !EMAIL_PATTERN.matcher(value).matches()) {
            throw new DomainException(DomainErrorCode.INVALID_DOCTOR, "El email del medico debe tener formato valido.");
        }
    }

    private static long digits(String value) {
        return Objects.requireNonNull(value).chars().filter(Character::isDigit).count();
    }
}