package com.ceiba.agendamiento.domain.model;

import com.ceiba.agendamiento.domain.exception.DomainErrorCode;
import com.ceiba.agendamiento.domain.exception.DomainException;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class IdempotencyRecordTest {

    private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 6, 20, 10, 0);
    private static final LocalDateTime EXPIRES_AT = CREATED_AT.plusDays(1);

    @Test
    void createsStartedRecord() {
        IdempotencyRecord record = IdempotencyRecord.started("key-1", "OP", "hash", CREATED_AT, EXPIRES_AT);

        assertThat(record.isCompleted()).isFalse();
        assertThat(record.responseReference()).isNull();
    }

    @Test
    void completesRecordWithResponseReference() {
        IdempotencyRecord record = IdempotencyRecord.started("key-1", "OP", "hash", CREATED_AT, EXPIRES_AT)
                .complete("app-1");

        assertThat(record.isCompleted()).isTrue();
        assertThat(record.responseReference()).isEqualTo("app-1");
    }

    @Test
    void rejectsNullRequiredText() {
        assertInvalid(() -> IdempotencyRecord.started(null, "OP", "hash", CREATED_AT, EXPIRES_AT));
    }

    @Test
    void rejectsBlankRequiredText() {
        assertInvalid(() -> IdempotencyRecord.started(" ", "OP", "hash", CREATED_AT, EXPIRES_AT));
    }

    @Test
    void rejectsBlankOperation() {
        assertInvalid(() -> IdempotencyRecord.started("key-1", " ", "hash", CREATED_AT, EXPIRES_AT));
    }

    @Test
    void rejectsBlankRequestHash() {
        assertInvalid(() -> IdempotencyRecord.started("key-1", "OP", " ", CREATED_AT, EXPIRES_AT));
    }

    @Test
    void rejectsBlankResponseReference() {
        IdempotencyRecord record = IdempotencyRecord.started("key-1", "OP", "hash", CREATED_AT, EXPIRES_AT);

        assertInvalid(() -> record.complete(" "));
    }

    @Test
    void acceptsNonBlankResponseReference() {
        IdempotencyRecord record = new IdempotencyRecord("key-1", "OP", "hash", "app-1", CREATED_AT, EXPIRES_AT);

        assertThat(record.isCompleted()).isTrue();
    }

    @Test
    void rejectsNullCreatedAt() {
        assertInvalid(() -> IdempotencyRecord.started("key-1", "OP", "hash", null, EXPIRES_AT));
    }

    @Test
    void rejectsNullExpiresAt() {
        assertInvalid(() -> IdempotencyRecord.started("key-1", "OP", "hash", CREATED_AT, null));
    }

    @Test
    void rejectsExpiresAtEqualToCreatedAt() {
        assertInvalid(() -> IdempotencyRecord.started("key-1", "OP", "hash", CREATED_AT, CREATED_AT));
    }

    @Test
    void rejectsExpiresAtBeforeCreatedAt() {
        assertInvalid(() -> IdempotencyRecord.started("key-1", "OP", "hash", CREATED_AT, CREATED_AT.minusSeconds(1)));
    }

    private static void assertInvalid(Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(DomainException.class,
                        error -> assertThat(error.code()).isEqualTo(DomainErrorCode.INVALID_IDEMPOTENCY));
    }
}
