package com.ceiba.agendamiento.application.usecase;

import com.ceiba.agendamiento.application.service.AppointmentBookingValidator;
import com.ceiba.agendamiento.domain.exception.DomainErrorCode;
import com.ceiba.agendamiento.domain.exception.DomainException;
import com.ceiba.agendamiento.domain.model.Appointment;
import com.ceiba.agendamiento.domain.port.AppointmentRepositoryPort;
import com.ceiba.agendamiento.domain.port.IdGeneratorPort;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Objects;

public class RescheduleAppointmentUseCase {

    private final AppointmentRepositoryPort appointmentRepository;
    private final CancelAppointmentUseCase cancelAppointmentUseCase;
    private final AppointmentBookingValidator bookingValidator;
    private final IdGeneratorPort idGenerator;
    private final Clock clock;

    public RescheduleAppointmentUseCase(AppointmentRepositoryPort appointmentRepository,
                                        CancelAppointmentUseCase cancelAppointmentUseCase,
                                        AppointmentBookingValidator bookingValidator,
                                        IdGeneratorPort idGenerator,
                                        Clock clock) {
        this.appointmentRepository = Objects.requireNonNull(appointmentRepository, "appointmentRepository es obligatorio.");
        this.cancelAppointmentUseCase = Objects.requireNonNull(cancelAppointmentUseCase, "cancelAppointmentUseCase es obligatorio.");
        this.bookingValidator = Objects.requireNonNull(bookingValidator, "bookingValidator es obligatorio.");
        this.idGenerator = Objects.requireNonNull(idGenerator, "idGenerator es obligatorio.");
        this.clock = Objects.requireNonNull(clock, "clock es obligatorio.");
    }

    public Appointment execute(RescheduleAppointmentCommand command) {
        Objects.requireNonNull(command, "command es obligatorio.");
        Appointment current = findAppointment(command.appointmentId());
        bookingValidator.validate(current.patientId(), current.doctorId(), command.newScheduledAt());
        cancelAppointmentUseCase.execute(current.id());
        Appointment replacement = Appointment.scheduled(idGenerator.newId(), current.patientId(), current.doctorId(),
                command.newScheduledAt(), LocalDateTime.now(clock));
        return appointmentRepository.save(replacement);
    }

    private Appointment findAppointment(String appointmentId) {
        if (appointmentId == null || appointmentId.isBlank()) {
            throw notFound();
        }
        return appointmentRepository.findById(appointmentId).orElseThrow(RescheduleAppointmentUseCase::notFound);
    }

    private static DomainException notFound() {
        return new DomainException(DomainErrorCode.APPOINTMENT_NOT_FOUND, "La cita no existe.");
    }
}
