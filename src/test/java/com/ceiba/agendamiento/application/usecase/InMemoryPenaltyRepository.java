package com.ceiba.agendamiento.application.usecase;

import com.ceiba.agendamiento.domain.model.Penalty;
import com.ceiba.agendamiento.domain.port.PenaltyRepositoryPort;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class InMemoryPenaltyRepository implements PenaltyRepositoryPort {

    private final List<Penalty> penalties = new ArrayList<>();

    @Override
    public Penalty save(Penalty penalty) {
        penalties.add(penalty);
        return penalty;
    }

    @Override
    public long countByPatientIdAndCreatedAtAfter(String patientId, LocalDateTime fromInclusive) {
        return penalties.stream()
                .filter(penalty -> penalty.patientId().equals(patientId))
                .filter(penalty -> !penalty.createdAt().isBefore(fromInclusive))
                .count();
    }

    List<Penalty> all() {
        return new ArrayList<>(penalties);
    }
}
