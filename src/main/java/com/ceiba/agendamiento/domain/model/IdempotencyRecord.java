package com.ceiba.agendamiento.domain.model;

import com.ceiba.agendamiento.domain.exception.DomainErrorCode;
import com.ceiba.agendamiento.domain.exception.DomainException;

import java.time.LocalDateTime;

public record IdempotencyRecord(
        String key,
        String operation,
        String requestHash,
        String responseReference,
        LocalDateTime createdAt,
        LocalDateTime expiresAt
) {

    public IdempotencyRecord {
        requireText(key, "La clave de idempotencia es obligatoria.");
        requireText(operation, "La operacion idempotente es obligatoria.");
        requireText(requestHash, "El hash de la solicitud idempotente es obligatorio.");
        if (responseReference != null && responseReference.isBlank()) {
            throw invalid("La referencia de respuesta idempotente no puede estar vacia.");
        }
        if (createdAt == null) {
            throw invalid("La fecha de creacion idempotente es obligatoria.");
        }
        if (expiresAt == null) {
            throw invalid("La fecha de expiracion idempotente es obligatoria.");
        }
        if (!expiresAt.isAfter(createdAt)) {
            throw invalid("La fecha de expiracion idempotente debe ser posterior a la creacion.");
        }
    }

    public static IdempotencyRecord started(String key, String operation, String requestHash,
                                            LocalDateTime createdAt, LocalDateTime expiresAt) {
        return new IdempotencyRecord(key, operation, requestHash, null, createdAt, expiresAt);
    }

    public IdempotencyRecord complete(String responseReference) {
        return new IdempotencyRecord(key, operation, requestHash, responseReference, createdAt, expiresAt);
    }

    public boolean isCompleted() {
        return responseReference != null;
    }

    private static void requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw invalid(message);
        }
    }

    private static DomainException invalid(String message) {
        return new DomainException(DomainErrorCode.INVALID_IDEMPOTENCY, message);
    }
}
