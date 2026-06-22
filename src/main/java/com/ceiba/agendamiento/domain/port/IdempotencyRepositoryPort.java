package com.ceiba.agendamiento.domain.port;

import com.ceiba.agendamiento.domain.model.IdempotencyRecord;

import java.util.Optional;

public interface IdempotencyRepositoryPort {

    Optional<IdempotencyRecord> findByKey(String key);

    IdempotencyRecord save(IdempotencyRecord record);
}
