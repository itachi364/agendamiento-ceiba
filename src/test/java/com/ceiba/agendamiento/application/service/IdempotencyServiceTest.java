package com.ceiba.agendamiento.application.service;

import com.ceiba.agendamiento.application.usecase.InMemoryIdempotencyRepository;
import com.ceiba.agendamiento.domain.exception.DomainErrorCode;
import com.ceiba.agendamiento.domain.exception.DomainException;
import com.ceiba.agendamiento.domain.model.IdempotencyRecord;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class IdempotencyServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-06-20T10:00:00Z"), ZoneOffset.UTC);
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 6, 20, 10, 0);

    @Test
    void executesNewRequestAndStoresCompletedReference() {
        InMemoryIdempotencyRepository repository = new InMemoryIdempotencyRepository();
        IdempotencyService service = service(repository);

        String result = service.execute("key-1", "OP", "hash", () -> "app-1", value -> value, value -> "previous");

        assertThat(result).isEqualTo("app-1");
        assertThat(repository.findByKey("key-1"))
                .get()
                .extracting(IdempotencyRecord::responseReference)
                .isEqualTo("app-1");
    }

    @Test
    void returnsPreviousResultWhenKeyOperationAndHashMatchCompletedRecord() {
        InMemoryIdempotencyRepository repository = new InMemoryIdempotencyRepository();
        repository.save(IdempotencyRecord.started("key-1", "OP", "hash", NOW, NOW.plusDays(1)).complete("app-1"));
        IdempotencyService service = service(repository);
        AtomicInteger executions = new AtomicInteger();

        String result = service.execute("key-1", "OP", "hash", () -> {
            executions.incrementAndGet();
            return "new";
        }, value -> value, value -> "previous-" + value);

        assertThat(result).isEqualTo("previous-app-1");
        assertThat(executions).hasValue(0);
    }

    @Test
    void rejectsSameKeyWithDifferentOperation() {
        InMemoryIdempotencyRepository repository = new InMemoryIdempotencyRepository();
        repository.save(IdempotencyRecord.started("key-1", "OTHER", "hash", NOW, NOW.plusDays(1)).complete("app-1"));

        assertDomainError(() -> service(repository).execute("key-1", "OP", "hash", () -> "new", value -> value, value -> value),
                DomainErrorCode.IDEMPOTENCY_PAYLOAD_CONFLICT);
    }

    @Test
    void rejectsSameKeyWithDifferentHash() {
        InMemoryIdempotencyRepository repository = new InMemoryIdempotencyRepository();
        repository.save(IdempotencyRecord.started("key-1", "OP", "other-hash", NOW, NOW.plusDays(1)).complete("app-1"));

        assertDomainError(() -> service(repository).execute("key-1", "OP", "hash", () -> "new", value -> value, value -> value),
                DomainErrorCode.IDEMPOTENCY_PAYLOAD_CONFLICT);
    }

    @Test
    void rejectsInProgressRequestWithSameKeyOperationAndHash() {
        InMemoryIdempotencyRepository repository = new InMemoryIdempotencyRepository();
        repository.save(IdempotencyRecord.started("key-1", "OP", "hash", NOW, NOW.plusDays(1)));

        assertDomainError(() -> service(repository).execute("key-1", "OP", "hash", () -> "new", value -> value, value -> value),
                DomainErrorCode.IDEMPOTENCY_IN_PROGRESS);
    }

    @Test
    void rejectsNullKey() {
        assertDomainError(() -> service(new InMemoryIdempotencyRepository()).execute(null, "OP", "hash", () -> "new", value -> value, value -> value),
                DomainErrorCode.INVALID_IDEMPOTENCY);
    }

    @Test
    void rejectsBlankOperation() {
        assertDomainError(() -> service(new InMemoryIdempotencyRepository()).execute("key-1", " ", "hash", () -> "new", value -> value, value -> value),
                DomainErrorCode.INVALID_IDEMPOTENCY);
    }

    @Test
    void rejectsBlankHash() {
        assertDomainError(() -> service(new InMemoryIdempotencyRepository()).execute("key-1", "OP", " ", () -> "new", value -> value, value -> value),
                DomainErrorCode.INVALID_IDEMPOTENCY);
    }

    @Test
    void rejectsZeroTimeToLive() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new IdempotencyService(new InMemoryIdempotencyRepository(), CLOCK, Duration.ZERO));
    }

    @Test
    void rejectsNegativeTimeToLive() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new IdempotencyService(new InMemoryIdempotencyRepository(), CLOCK, Duration.ofSeconds(-1)));
    }

    private static IdempotencyService service(InMemoryIdempotencyRepository repository) {
        return new IdempotencyService(repository, CLOCK, Duration.ofDays(1));
    }

    private static void assertDomainError(Runnable action, String code) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(DomainException.class,
                        error -> assertThat(error.code()).isEqualTo(code));
    }
}
