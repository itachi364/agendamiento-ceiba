package com.ceiba.agendamiento.infrastructure.persistence.memory;

import com.ceiba.agendamiento.domain.model.IdempotencyRecord;
import com.ceiba.agendamiento.domain.port.IdempotencyRepositoryPort;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryIdempotencyRepositoryAdapter implements IdempotencyRepositoryPort {

    private final Map<String, IdempotencyRecord> records = new ConcurrentHashMap<>();

    @Override
    public Optional<IdempotencyRecord> findByKey(String key) {
        return Optional.ofNullable(records.get(key));
    }

    @Override
    public IdempotencyRecord save(IdempotencyRecord record) {
        records.put(record.key(), record);
        return record;
    }
}