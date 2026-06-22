package com.ceiba.agendamiento.domain.model;

import com.ceiba.agendamiento.domain.exception.DomainErrorCode;
import com.ceiba.agendamiento.domain.exception.DomainException;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PenaltyTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 6, 20, 10, 0);

    @Test
    void createsPenalty() {
        Penalty penalty = new Penalty("pen-1", "pat-1", "app-1", NOW, "Cancelacion tardia");

        assertThat(penalty.patientId()).isEqualTo("pat-1");
        assertThat(penalty.reason()).isEqualTo("Cancelacion tardia");
    }

    @Test
    void rejectsNullId() {
        assertInvalidPenalty(() -> new Penalty(null, "pat-1", "app-1", NOW, "Cancelacion tardia"));
    }

    @Test
    void rejectsBlankId() {
        assertInvalidPenalty(() -> new Penalty(" ", "pat-1", "app-1", NOW, "Cancelacion tardia"));
    }

    @Test
    void rejectsBlankPatientId() {
        assertInvalidPenalty(() -> new Penalty("pen-1", " ", "app-1", NOW, "Cancelacion tardia"));
    }

    @Test
    void rejectsBlankAppointmentId() {
        assertInvalidPenalty(() -> new Penalty("pen-1", "pat-1", " ", NOW, "Cancelacion tardia"));
    }

    @Test
    void rejectsBlankReason() {
        assertInvalidPenalty(() -> new Penalty("pen-1", "pat-1", "app-1", NOW, " "));
    }

    @Test
    void rejectsNullCreatedAt() {
        assertInvalidPenalty(() -> new Penalty("pen-1", "pat-1", "app-1", null, "Cancelacion tardia"));
    }

    private static void assertInvalidPenalty(Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(DomainException.class,
                        error -> assertThat(error.code()).isEqualTo(DomainErrorCode.INVALID_PENALTY));
    }
}