package com.ceiba.agendamiento.domain.policy;

import com.ceiba.agendamiento.application.usecase.InMemoryPenaltyRepository;
import com.ceiba.agendamiento.domain.exception.DomainErrorCode;
import com.ceiba.agendamiento.domain.exception.DomainException;
import com.ceiba.agendamiento.domain.model.Penalty;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PenaltyPolicyTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-06-20T10:00:00Z"), ZoneOffset.UTC);

    @Test
    void acceptsPatientWithLessThanThreeActivePenalties() {
        InMemoryPenaltyRepository repository = new InMemoryPenaltyRepository();
        repository.save(new Penalty("pen-1", "pat-1", "app-1", LocalDateTime.of(2026, 6, 1, 10, 0), "Cancelacion tardia"));
        repository.save(new Penalty("pen-2", "pat-1", "app-2", LocalDateTime.of(2026, 6, 2, 10, 0), "Cancelacion tardia"));
        repository.save(new Penalty("old", "pat-1", "app-old", LocalDateTime.of(2026, 5, 1, 10, 0), "Cancelacion tardia"));

        new PenaltyPolicy(repository, CLOCK).validatePatientCanBook("pat-1");
    }

    @Test
    void rejectsPatientWithThreeActivePenalties() {
        InMemoryPenaltyRepository repository = new InMemoryPenaltyRepository();
        repository.save(new Penalty("pen-1", "pat-1", "app-1", LocalDateTime.of(2026, 6, 1, 10, 0), "Cancelacion tardia"));
        repository.save(new Penalty("pen-2", "pat-1", "app-2", LocalDateTime.of(2026, 6, 2, 10, 0), "Cancelacion tardia"));
        repository.save(new Penalty("pen-3", "pat-1", "app-3", LocalDateTime.of(2026, 6, 3, 10, 0), "Cancelacion tardia"));

        assertThatThrownBy(() -> new PenaltyPolicy(repository, CLOCK).validatePatientCanBook("pat-1"))
                .isInstanceOfSatisfying(DomainException.class,
                        error -> assertThat(error.code()).isEqualTo(DomainErrorCode.PATIENT_BLOCKED_BY_PENALTIES));
    }
}