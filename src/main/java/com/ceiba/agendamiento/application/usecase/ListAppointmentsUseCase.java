package com.ceiba.agendamiento.application.usecase;

import com.ceiba.agendamiento.domain.model.Appointment;
import com.ceiba.agendamiento.domain.model.AppointmentSearchCriteria;
import com.ceiba.agendamiento.domain.port.AppointmentRepositoryPort;

import java.util.List;
import java.util.Objects;

public class ListAppointmentsUseCase {

    private final AppointmentRepositoryPort appointmentRepository;

    public ListAppointmentsUseCase(AppointmentRepositoryPort appointmentRepository) {
        this.appointmentRepository = Objects.requireNonNull(appointmentRepository, "appointmentRepository es obligatorio.");
    }

    public List<Appointment> execute(ListAppointmentsQuery query) {
        Objects.requireNonNull(query, "query es obligatorio.");
        AppointmentSearchCriteria criteria = new AppointmentSearchCriteria(query.doctorId(), query.patientId(),
                query.status(), query.startDateTime(), query.endDateTime());
        return appointmentRepository.findByCriteria(criteria);
    }
}