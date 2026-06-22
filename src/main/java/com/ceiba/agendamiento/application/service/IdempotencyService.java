package com.ceiba.agendamiento.application.service;

import com.ceiba.agendamiento.domain.exception.DomainErrorCode;
import com.ceiba.agendamiento.domain.exception.DomainException;
import com.ceiba.agendamiento.domain.model.IdempotencyRecord;
import com.ceiba.agendamiento.domain.port.IdempotencyRepositoryPort;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;

public class IdempotencyService {

    private final IdempotencyRepositoryPort idempotencyRepository;
    private final Clock clock;
    private final Duration timeToLive;

    public IdempotencyService(IdempotencyRepositoryPort idempotencyRepository, Clock clock, Duration timeToLive) {
        this.idempotencyRepository = Objects.requireNonNull(idempotencyRepository, "idempotencyRepository es obligatorio.");
        this.clock = Objects.requireNonNull(clock, "clock es obligatorio.");
        this.timeToLive = Objects.requireNonNull(timeToLive, "timeToLive es obligatorio.");
        if (timeToLive.isZero() || timeToLive.isNegative()) {
            throw new IllegalArgumentException("timeToLive debe ser positivo.");
        }
    }

    public <T> T execute(String key, String operation, String requestHash, Supplier<T> action,
                         Function<T, String> responseReferenceExtractor,
                         Function<String, T> previousResultResolver) {
        requireText(key, "La clave de idempotencia es obligatoria.");
        requireText(operation, "La operacion idempotente es obligatoria.");
        requireText(requestHash, "El hash de la solicitud idempotente es obligatorio.");
        Objects.requireNonNull(action, "action es obligatorio.");
        Objects.requireNonNull(responseReferenceExtractor, "responseReferenceExtractor es obligatorio.");
        Objects.requireNonNull(previousResultResolver, "previousResultResolver es obligatorio.");

        return idempotencyRepository.findByKey(key)
                .map(record -> resolveExisting(record, operation, requestHash, previousResultResolver))
                .orElseGet(() -> executeNew(key, operation, requestHash, action, responseReferenceExtractor));
    }

    private <T> T resolveExisting(IdempotencyRecord record, String operation, String requestHash,
                                  Function<String, T> previousResultResolver) {
        if (!record.operation().equals(operation) || !record.requestHash().equals(requestHash)) {
            throw new DomainException(DomainErrorCode.IDEMPOTENCY_PAYLOAD_CONFLICT,
                    "La clave de idempotencia ya fue usada con una solicitud diferente.");
        }
        if (record.isCompleted()) {
            return previousResultResolver.apply(record.responseReference());
        }
        throw new DomainException(DomainErrorCode.IDEMPOTENCY_IN_PROGRESS,
                "La solicitud idempotente esta en proceso.");
    }

    private <T> T executeNew(String key, String operation, String requestHash, Supplier<T> action,
                             Function<T, String> responseReferenceExtractor) {
        LocalDateTime now = LocalDateTime.now(clock);
        IdempotencyRecord started = IdempotencyRecord.started(key, operation, requestHash, now, now.plus(timeToLive));
        idempotencyRepository.save(started);
        T result = action.get();
        idempotencyRepository.save(started.complete(responseReferenceExtractor.apply(result)));
        return result;
    }

    private static void requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new DomainException(DomainErrorCode.INVALID_IDEMPOTENCY, message);
        }
    }
}
