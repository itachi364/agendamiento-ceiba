package com.ceiba.agendamiento.application.usecase;

import com.ceiba.agendamiento.domain.exception.DomainErrorCode;
import com.ceiba.agendamiento.domain.exception.DomainException;
import com.ceiba.agendamiento.domain.model.Appointment;
import com.ceiba.agendamiento.domain.port.AppointmentRepositoryPort;

import java.util.Objects;

public class GetAppointmentUseCase {

    private final AppointmentRepositoryPort appointmentRepository;

    public GetAppointmentUseCase(AppointmentRepositoryPort appointmentRepository) {
        this.appointmentRepository = Objects.requireNonNull(appointmentRepository, "appointmentRepository es obligatorio.");
    }

    public Appointment execute(String id) {
        if (id == null || id.isBlank()) {
            throw new DomainException(DomainErrorCode.APPOINTMENT_NOT_FOUND, "La cita no existe.");
        }
        return appointmentRepository.findById(id)
                .orElseThrow(() -> new DomainException(DomainErrorCode.APPOINTMENT_NOT_FOUND, "La cita no existe."));
    }
}