package com.ceiba.agendamiento.application.usecase;

import com.ceiba.agendamiento.application.service.AppointmentBookingValidator;
import com.ceiba.agendamiento.domain.model.Appointment;
import com.ceiba.agendamiento.domain.policy.AppointmentConflictPolicy;
import com.ceiba.agendamiento.domain.policy.PenaltyPolicy;
import com.ceiba.agendamiento.domain.policy.SchedulePolicy;
import com.ceiba.agendamiento.domain.port.AppointmentRepositoryPort;
import com.ceiba.agendamiento.domain.port.DoctorRepositoryPort;
import com.ceiba.agendamiento.domain.port.IdGeneratorPort;
import com.ceiba.agendamiento.domain.port.PatientRepositoryPort;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Objects;

public class ReserveAppointmentUseCase {

    private final AppointmentRepositoryPort appointmentRepository;
    private final IdGeneratorPort idGenerator;
    private final AppointmentBookingValidator bookingValidator;
    private final Clock clock;

    public ReserveAppointmentUseCase(AppointmentRepositoryPort appointmentRepository,
                                     DoctorRepositoryPort doctorRepository,
                                     PatientRepositoryPort patientRepository,
                                     IdGeneratorPort idGenerator,
                                     SchedulePolicy schedulePolicy,
                                     AppointmentConflictPolicy conflictPolicy,
                                     PenaltyPolicy penaltyPolicy,
                                     Clock clock) {
        this(appointmentRepository, idGenerator,
                new AppointmentBookingValidator(doctorRepository, patientRepository, schedulePolicy, conflictPolicy, penaltyPolicy),
                clock);
    }

    public ReserveAppointmentUseCase(AppointmentRepositoryPort appointmentRepository,
                                     IdGeneratorPort idGenerator,
                                     AppointmentBookingValidator bookingValidator,
                                     Clock clock) {
        this.appointmentRepository = Objects.requireNonNull(appointmentRepository, "appointmentRepository es obligatorio.");
        this.idGenerator = Objects.requireNonNull(idGenerator, "idGenerator es obligatorio.");
        this.bookingValidator = Objects.requireNonNull(bookingValidator, "bookingValidator es obligatorio.");
        this.clock = Objects.requireNonNull(clock, "clock es obligatorio.");
    }

    public Appointment execute(ReserveAppointmentCommand command) {
        Objects.requireNonNull(command, "command es obligatorio.");
        bookingValidator.validate(command.patientId(), command.doctorId(), command.scheduledAt());
        Appointment appointment = Appointment.scheduled(idGenerator.newId(), command.patientId(), command.doctorId(),
                command.scheduledAt(), LocalDateTime.now(clock));
        return appointmentRepository.save(appointment);
    }
}
