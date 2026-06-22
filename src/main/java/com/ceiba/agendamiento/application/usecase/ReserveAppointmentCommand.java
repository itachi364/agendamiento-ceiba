package com.ceiba.agendamiento.application.usecase;

import java.time.LocalDateTime;

public record ReserveAppointmentCommand(
        String patientId,
        String doctorId,
        LocalDateTime scheduledAt
) {
}