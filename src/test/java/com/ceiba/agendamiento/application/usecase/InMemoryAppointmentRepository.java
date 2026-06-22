package com.ceiba.agendamiento.application.usecase;

import com.ceiba.agendamiento.domain.model.Appointment;
import com.ceiba.agendamiento.domain.model.AppointmentSearchCriteria;
import com.ceiba.agendamiento.domain.model.AppointmentStatus;
import com.ceiba.agendamiento.domain.port.AppointmentRepositoryPort;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryAppointmentRepository implements AppointmentRepositoryPort {

    private final Map<String, Appointment> appointments = new LinkedHashMap<>();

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
                .anyMatch(appointment -> appointment.status() == AppointmentStatus.PROGRAMADA
                        && appointment.doctorId().equals(doctorId)
                        && appointment.scheduledAt().equals(scheduledAt));
    }

    @Override
    public boolean existsScheduledByPatientAndScheduledAt(String patientId, LocalDateTime scheduledAt) {
        return appointments.values().stream()
                .anyMatch(appointment -> appointment.status() == AppointmentStatus.PROGRAMADA
                        && appointment.patientId().equals(patientId)
                        && appointment.scheduledAt().equals(scheduledAt));
    }

    @Override
    public List<Appointment> findScheduledByDoctorAndDateRange(String doctorId, LocalDateTime start, LocalDateTime end) {
        return appointments.values().stream()
                .filter(appointment -> appointment.status() == AppointmentStatus.PROGRAMADA)
                .filter(appointment -> appointment.doctorId().equals(doctorId))
                .filter(appointment -> start == null || !appointment.scheduledAt().isBefore(start))
                .filter(appointment -> end == null || !appointment.scheduledAt().isAfter(end))
                .toList();
    }

    @Override
    public List<Appointment> findByCriteria(AppointmentSearchCriteria criteria) {
        return appointments.values().stream()
                .filter(appointment -> criteria.doctorId() == null || appointment.doctorId().equals(criteria.doctorId()))
                .filter(appointment -> criteria.patientId() == null || appointment.patientId().equals(criteria.patientId()))
                .filter(appointment -> criteria.status() == null || appointment.status() == criteria.status())
                .filter(appointment -> criteria.startDateTime() == null || !appointment.scheduledAt().isBefore(criteria.startDateTime()))
                .filter(appointment -> criteria.endDateTime() == null || !appointment.scheduledAt().isAfter(criteria.endDateTime()))
                .toList();
    }

    List<Appointment> all() {
        return new ArrayList<>(appointments.values());
    }
}