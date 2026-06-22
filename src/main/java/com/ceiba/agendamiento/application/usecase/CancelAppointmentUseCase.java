package com.ceiba.agendamiento.application.usecase;

import com.ceiba.agendamiento.domain.exception.DomainErrorCode;
import com.ceiba.agendamiento.domain.exception.DomainException;
import com.ceiba.agendamiento.domain.model.Appointment;
import com.ceiba.agendamiento.domain.model.Penalty;
import com.ceiba.agendamiento.domain.port.AppointmentRepositoryPort;
import com.ceiba.agendamiento.domain.port.IdGeneratorPort;
import com.ceiba.agendamiento.domain.port.PenaltyRepositoryPort;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Objects;

public class CancelAppointmentUseCase {

    private static final String LATE_CANCELLATION_REASON = "Cancelacion tardia";

    private final AppointmentRepositoryPort appointmentRepository;
    private final PenaltyRepositoryPort penaltyRepository;
    private final IdGeneratorPort idGenerator;
    private final Clock clock;

    public CancelAppointmentUseCase(AppointmentRepositoryPort appointmentRepository,
                                    PenaltyRepositoryPort penaltyRepository,
                                    IdGeneratorPort idGenerator,
                                    Clock clock) {
        this.appointmentRepository = Objects.requireNonNull(appointmentRepository, "appointmentRepository es obligatorio.");
        this.penaltyRepository = Objects.requireNonNull(penaltyRepository, "penaltyRepository es obligatorio.");
        this.idGenerator = Objects.requireNonNull(idGenerator, "idGenerator es obligatorio.");
        this.clock = Objects.requireNonNull(clock, "clock es obligatorio.");
    }

    public Appointment execute(String appointmentId) {
        Appointment appointment = findAppointment(appointmentId);
        LocalDateTime now = LocalDateTime.now(clock);
        Appointment cancelled = appointment.cancel(now);
        Appointment saved = appointmentRepository.save(cancelled);
        if (isLateCancellation(appointment, now)) {
            penaltyRepository.save(new Penalty(idGenerator.newId(), appointment.patientId(), appointment.id(), now,
                    LATE_CANCELLATION_REASON));
        }
        return saved;
    }

    private Appointment findAppointment(String appointmentId) {
        if (appointmentId == null || appointmentId.isBlank()) {
            throw notFound();
        }
        return appointmentRepository.findById(appointmentId).orElseThrow(CancelAppointmentUseCase::notFound);
    }

    private static boolean isLateCancellation(Appointment appointment, LocalDateTime cancellationTime) {
        return cancellationTime.isAfter(appointment.scheduledAt().minusHours(2));
    }

    private static DomainException notFound() {
        return new DomainException(DomainErrorCode.APPOINTMENT_NOT_FOUND, "La cita no existe.");
    }
}
