package com.ceiba.agendamiento.application.usecase;

import java.time.LocalDateTime;

public record RescheduleAppointmentCommand(String appointmentId, LocalDateTime newScheduledAt) {
}
