package com.ceiba.agendamiento.infrastructure.persistence.memory;

import com.ceiba.agendamiento.domain.model.Appointment;
import com.ceiba.agendamiento.domain.model.AppointmentSearchCriteria;
import com.ceiba.agendamiento.domain.model.AppointmentStatus;
import com.ceiba.agendamiento.domain.model.Doctor;
import com.ceiba.agendamiento.domain.model.IdempotencyRecord;
import com.ceiba.agendamiento.domain.model.Patient;
import com.ceiba.agendamiento.domain.model.Penalty;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryPersistenceAdaptersTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-06-21T10:00:00Z"), ZoneOffset.UTC);
    private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 6, 21, 10, 0);
    private static final LocalDateTime SLOT = LocalDateTime.of(2026, 6, 22, 8, 0);

    @Test
    void storesAndFindsDoctors() {
        InMemoryDoctorRepositoryAdapter repository = new InMemoryDoctorRepositoryAdapter();
        Doctor doctor = new Doctor("doc-1", "Dra. Maria Gonzalez", "Cardiologia", null, null);

        repository.save(doctor);

        assertThat(repository.findById("doc-1")).contains(doctor);
        assertThat(repository.findById("missing")).isEmpty();
        assertThat(repository.findAll()).containsExactly(doctor);
    }

    @Test
    void storesAndFindsPatientsByIdAndDocument() {
        InMemoryPatientRepositoryAdapter repository = new InMemoryPatientRepositoryAdapter();
        Patient patient = Patient.create("pat-1", "Ana Perez", "1234567", "5551000", "ana@medisalud.com", null, CLOCK);

        repository.save(patient);

        assertThat(repository.findById("pat-1")).contains(patient);
        assertThat(repository.findById("missing")).isEmpty();
        assertThat(repository.findByIdentityDocument("1234567")).contains(patient);
        assertThat(repository.findByIdentityDocument("7654321")).isEmpty();
        assertThat(repository.existsByIdentityDocument("1234567")).isTrue();
        assertThat(repository.existsByIdentityDocument("7654321")).isFalse();
    }

    @Test
    void storesAndFindsIdempotencyRecords() {
        InMemoryIdempotencyRepositoryAdapter repository = new InMemoryIdempotencyRepositoryAdapter();
        IdempotencyRecord record = IdempotencyRecord.started("key-1", "OP", "hash", CREATED_AT, CREATED_AT.plusDays(1));

        repository.save(record);

        assertThat(repository.findByKey("key-1")).contains(record);
        assertThat(repository.findByKey("missing")).isEmpty();
    }

    @Test
    void countsPenaltiesByPatientAndDateRange() {
        InMemoryPenaltyRepositoryAdapter repository = new InMemoryPenaltyRepositoryAdapter();
        repository.save(new Penalty("pen-1", "pat-1", "app-1", CREATED_AT.minusDays(1), "Cancelacion tardia"));
        repository.save(new Penalty("pen-2", "pat-1", "app-2", CREATED_AT.minusDays(40), "Cancelacion tardia"));
        repository.save(new Penalty("pen-3", "pat-2", "app-3", CREATED_AT.minusDays(1), "Cancelacion tardia"));

        assertThat(repository.countByPatientIdAndCreatedAtAfter("pat-1", CREATED_AT.minusDays(30))).isEqualTo(1);
        assertThat(repository.countByPatientIdAndCreatedAtAfter("pat-3", CREATED_AT.minusDays(30))).isZero();
    }

    @Test
    void findsAppointmentConflictsAndFiltersByCriteria() {
        InMemoryAppointmentRepositoryAdapter repository = new InMemoryAppointmentRepositoryAdapter();
        Appointment scheduled = Appointment.scheduled("app-1", "pat-1", "doc-1", SLOT, CREATED_AT);
        Appointment otherDoctor = Appointment.scheduled("app-2", "pat-2", "doc-2", SLOT.plusHours(1), CREATED_AT);
        Appointment cancelled = Appointment.scheduled("app-3", "pat-3", "doc-1", SLOT.plusHours(2), CREATED_AT).cancel(CREATED_AT.plusMinutes(1));
        repository.save(scheduled);
        repository.save(otherDoctor);
        repository.save(cancelled);

        assertThat(repository.findById("app-1")).contains(scheduled);
        assertThat(repository.findById("missing")).isEmpty();
        assertThat(repository.existsScheduledByDoctorAndScheduledAt("doc-1", SLOT)).isTrue();
        assertThat(repository.existsScheduledByDoctorAndScheduledAt("doc-1", SLOT.plusHours(2))).isFalse();
        assertThat(repository.existsScheduledByDoctorAndScheduledAt("doc-9", SLOT)).isFalse();
        assertThat(repository.existsScheduledByPatientAndScheduledAt("pat-1", SLOT)).isTrue();
        assertThat(repository.existsScheduledByPatientAndScheduledAt("pat-3", SLOT.plusHours(2))).isFalse();
        assertThat(repository.existsScheduledByPatientAndScheduledAt("pat-9", SLOT)).isFalse();

        assertThat(repository.findScheduledByDoctorAndDateRange("doc-1", SLOT.minusMinutes(1), SLOT.plusMinutes(1)))
                .containsExactly(scheduled);
        assertThat(repository.findScheduledByDoctorAndDateRange("doc-1", null, null))
                .containsExactly(scheduled);
        assertThat(repository.findScheduledByDoctorAndDateRange("doc-1", SLOT.plusMinutes(1), SLOT.plusHours(4)))
                .isEmpty();
        assertThat(repository.findScheduledByDoctorAndDateRange("doc-1", SLOT.minusHours(1), SLOT.minusMinutes(1)))
                .isEmpty();

        assertThat(repository.findByCriteria(new AppointmentSearchCriteria(null, null, null, null, null)))
                .containsExactlyInAnyOrder(scheduled, otherDoctor, cancelled);
        assertThat(repository.findByCriteria(new AppointmentSearchCriteria("doc-1", "pat-1", AppointmentStatus.PROGRAMADA,
                SLOT.minusMinutes(1), SLOT.plusMinutes(1))))
                .containsExactly(scheduled);
        assertThat(repository.findByCriteria(new AppointmentSearchCriteria("doc-x", null, null, null, null))).isEmpty();
        assertThat(repository.findByCriteria(new AppointmentSearchCriteria("doc-1", "pat-x", null, null, null))).isEmpty();
        assertThat(repository.findByCriteria(new AppointmentSearchCriteria("doc-1", "pat-1", AppointmentStatus.CANCELADA, null, null))).isEmpty();
        assertThat(repository.findByCriteria(new AppointmentSearchCriteria("doc-1", "pat-1", AppointmentStatus.PROGRAMADA,
                SLOT.plusMinutes(1), null))).isEmpty();
        assertThat(repository.findByCriteria(new AppointmentSearchCriteria("doc-1", "pat-1", AppointmentStatus.PROGRAMADA,
                null, SLOT.minusMinutes(1)))).isEmpty();
    }
}