package com.ceiba.agendamiento.domain.policy;

import com.ceiba.agendamiento.domain.exception.DomainErrorCode;
import com.ceiba.agendamiento.domain.exception.DomainException;
import com.ceiba.agendamiento.domain.port.PenaltyRepositoryPort;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Objects;

public class PenaltyPolicy {

    private static final int MAX_ACTIVE_PENALTIES = 3;
    private static final int ACTIVE_WINDOW_DAYS = 30;

    private final PenaltyRepositoryPort penaltyRepository;
    private final Clock clock;

    public PenaltyPolicy(PenaltyRepositoryPort penaltyRepository, Clock clock) {
        this.penaltyRepository = Objects.requireNonNull(penaltyRepository, "penaltyRepository es obligatorio.");
        this.clock = Objects.requireNonNull(clock, "clock es obligatorio.");
    }

    public void validatePatientCanBook(String patientId) {
        LocalDateTime from = LocalDateTime.now(clock).minusDays(ACTIVE_WINDOW_DAYS);
        long activePenalties = penaltyRepository.countByPatientIdAndCreatedAtAfter(patientId, from);
        if (activePenalties >= MAX_ACTIVE_PENALTIES) {
            throw new DomainException(DomainErrorCode.PATIENT_BLOCKED_BY_PENALTIES,
                    "El paciente tiene 3 o mas penalizaciones vigentes en los ultimos 30 dias.");
        }
    }
}