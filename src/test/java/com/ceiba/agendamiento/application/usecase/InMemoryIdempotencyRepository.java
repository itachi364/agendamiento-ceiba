package com.ceiba.agendamiento.application.usecase;

import com.ceiba.agendamiento.domain.model.IdempotencyRecord;
import com.ceiba.agendamiento.domain.port.IdempotencyRepositoryPort;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public class InMemoryIdempotencyRepository implements IdempotencyRepositoryPort {

    private final Map<String, IdempotencyRecord> records = new LinkedHashMap<>();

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
