package com.ceiba.agendamiento.infrastructure.persistence.memory;

import com.ceiba.agendamiento.domain.model.Appointment;
import com.ceiba.agendamiento.domain.model.AppointmentSearchCriteria;
import com.ceiba.agendamiento.domain.model.AppointmentStatus;
import com.ceiba.agendamiento.domain.port.AppointmentRepositoryPort;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryAppointmentRepositoryAdapter implements AppointmentRepositoryPort {

    private final Map<String, Appointment> appointments = new ConcurrentHashMap<>();

    @Override
    public Appointment save(Appointment appointment) {
        appointments.put(appointment.id(), appointment);
        return appointment;
    }

    @Override
    public Optional<Appointment> findById(String id) {
        return Optional.ofNullable(appointments.get(id));
    }

    @Override
    public boolean existsScheduledByDoctorAndScheduledAt(String doctorId, LocalDateTime scheduledAt) {
        return appointments.values().stream()
                .anyMatch(appointment -> isScheduled(appointment)
                        && appointment.doctorId().equals(doctorId)
                        && appointment.scheduledAt().equals(scheduledAt));
    }

    @Override
    public boolean existsScheduledByPatientAndScheduledAt(String patientId, LocalDateTime scheduledAt) {
        return appointments.values().stream()
                .anyMatch(appointment -> isScheduled(appointment)
                        && appointment.patientId().equals(patientId)
                        && appointment.scheduledAt().equals(scheduledAt));
    }

    @Override
    public List<Appointment> findScheduledByDoctorAndDateRange(String doctorId, LocalDateTime start, LocalDateTime end) {
        return appointments.values().stream()
                .filter(this::isScheduled)
                .filter(appointment -> appointment.doctorId().equals(doctorId))
                .filter(appointment -> isInsideRange(appointment.scheduledAt(), start, end))
                .toList();
    }

    @Override
    public List<Appointment> findByCriteria(AppointmentSearchCriteria criteria) {
        return appointments.values().stream()
                .filter(appointment -> matchesCriteria(appointment, criteria))
                .toList();
    }

    private boolean matchesCriteria(Appointment appointment, AppointmentSearchCriteria criteria) {
        return matchesText(criteria.doctorId(), appointment.doctorId())
                && matchesText(criteria.patientId(), appointment.patientId())
                && matchesStatus(criteria.status(), appointment.status())
                && isInsideRange(appointment.scheduledAt(), criteria.startDateTime(), criteria.endDateTime());
    }

    private boolean isInsideRange(LocalDateTime scheduledAt, LocalDateTime start, LocalDateTime end) {
        return (start == null || !scheduledAt.isBefore(start)) && (end == null || !scheduledAt.isAfter(end));
    }

    private boolean matchesText(String expected, String actual) {
        return expected == null || actual.equals(expected);
    }

    private boolean matchesStatus(AppointmentStatus expected, AppointmentStatus actual) {
        return expected == null || actual == expected;
    }

    private boolean isScheduled(Appointment appointment) {
        return appointment.status() == AppointmentStatus.PROGRAMADA;
    }
}