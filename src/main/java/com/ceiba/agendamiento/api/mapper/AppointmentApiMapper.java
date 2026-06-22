package com.ceiba.agendamiento.api.mapper;

import com.ceiba.agendamiento.api.dto.AppointmentResponse;
import com.ceiba.agendamiento.api.dto.AvailabilitySlotResponse;
import com.ceiba.agendamiento.api.dto.CreateAppointmentRequest;
import com.ceiba.agendamiento.api.dto.RescheduleAppointmentRequest;
import com.ceiba.agendamiento.application.usecase.RescheduleAppointmentCommand;
import com.ceiba.agendamiento.application.usecase.ReserveAppointmentCommand;
import com.ceiba.agendamiento.domain.model.Appointment;

import java.time.LocalDateTime;

public final class AppointmentApiMapper {

    private AppointmentApiMapper() {
    }

    public static ReserveAppointmentCommand toCommand(CreateAppointmentRequest request) {
        return new ReserveAppointmentCommand(request.patientId(), request.doctorId(), request.scheduledAt());
    }

    public static RescheduleAppointmentCommand toCommand(String appointmentId, RescheduleAppointmentRequest request) {
        return new RescheduleAppointmentCommand(appointmentId, request.newScheduledAt());
    }

    public static AppointmentResponse toResponse(Appointment appointment) {
        return new AppointmentResponse(appointment.id(), appointment.patientId(), appointment.doctorId(), appointment.scheduledAt(),
                appointment.status(), appointment.cancelledAt(), appointment.createdAt(), appointment.updatedAt());
    }

    public static AvailabilitySlotResponse toAvailabilityResponse(LocalDateTime startDateTime) {
        return new AvailabilitySlotResponse(startDateTime);
    }
}