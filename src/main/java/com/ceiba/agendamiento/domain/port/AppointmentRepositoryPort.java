package com.ceiba.agendamiento.domain.port;

import com.ceiba.agendamiento.domain.model.Appointment;
import com.ceiba.agendamiento.domain.model.AppointmentSearchCriteria;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface AppointmentRepositoryPort {

    Appointment save(Appointment appointment);

    Optional<Appointment> findById(String id);

    boolean existsScheduledByDoctorAndScheduledAt(String doctorId, LocalDateTime scheduledAt);

    boolean existsScheduledByPatientAndScheduledAt(String patientId, LocalDateTime scheduledAt);

    List<Appointment> findScheduledByDoctorAndDateRange(String doctorId, LocalDateTime start, LocalDateTime end);

    List<Appointment> findByCriteria(AppointmentSearchCriteria criteria);
}