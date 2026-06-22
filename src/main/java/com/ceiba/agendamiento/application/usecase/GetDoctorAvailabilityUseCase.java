package com.ceiba.agendamiento.application.usecase;

import com.ceiba.agendamiento.domain.exception.DomainErrorCode;
import com.ceiba.agendamiento.domain.exception.DomainException;
import com.ceiba.agendamiento.domain.model.Appointment;
import com.ceiba.agendamiento.domain.policy.SchedulePolicy;
import com.ceiba.agendamiento.domain.port.AppointmentRepositoryPort;
import com.ceiba.agendamiento.domain.port.DoctorRepositoryPort;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;

public class GetDoctorAvailabilityUseCase {

    private final DoctorRepositoryPort doctorRepository;
    private final AppointmentRepositoryPort appointmentRepository;
    private final SchedulePolicy schedulePolicy;

    public GetDoctorAvailabilityUseCase(DoctorRepositoryPort doctorRepository,
                                        AppointmentRepositoryPort appointmentRepository,
                                        SchedulePolicy schedulePolicy) {
        this.doctorRepository = Objects.requireNonNull(doctorRepository, "doctorRepository es obligatorio.");
        this.appointmentRepository = Objects.requireNonNull(appointmentRepository, "appointmentRepository es obligatorio.");
        this.schedulePolicy = Objects.requireNonNull(schedulePolicy, "schedulePolicy es obligatorio.");
    }

    public List<LocalDateTime> execute(DoctorAvailabilityQuery query) {
        Objects.requireNonNull(query, "query es obligatorio.");
        ensureDoctorExists(query.doctorId());
        LocalDateTime start = query.startDate() == null ? null : query.startDate().atStartOfDay();
        LocalDateTime end = query.endDate() == null ? null : query.endDate().atTime(LocalTime.MAX);
        List<LocalDateTime> occupiedSlots = appointmentRepository.findScheduledByDoctorAndDateRange(query.doctorId(), start, end)
                .stream()
                .map(Appointment::scheduledAt)
                .toList();
        return schedulePolicy.availableSlots(query.startDate(), query.endDate(), occupiedSlots);
    }

    private void ensureDoctorExists(String doctorId) {
        if (doctorId == null || doctorId.isBlank()) {
            throw new DomainException(DomainErrorCode.DOCTOR_NOT_FOUND, "El medico no existe.");
        }
        if (doctorRepository.findById(doctorId).isEmpty()) {
            throw new DomainException(DomainErrorCode.DOCTOR_NOT_FOUND, "El medico no existe.");
        }
    }
}