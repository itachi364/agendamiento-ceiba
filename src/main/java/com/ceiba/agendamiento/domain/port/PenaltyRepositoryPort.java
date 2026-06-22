package com.ceiba.agendamiento.domain.port;

import com.ceiba.agendamiento.domain.model.Penalty;

import java.time.LocalDateTime;

public interface PenaltyRepositoryPort {

    Penalty save(Penalty penalty);

    long countByPatientIdAndCreatedAtAfter(String patientId, LocalDateTime fromInclusive);
}