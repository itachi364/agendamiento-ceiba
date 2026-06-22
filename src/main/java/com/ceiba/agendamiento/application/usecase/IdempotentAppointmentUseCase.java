package com.ceiba.agendamiento.application.usecase;

import com.ceiba.agendamiento.application.service.IdempotencyService;
import com.ceiba.agendamiento.domain.exception.DomainErrorCode;
import com.ceiba.agendamiento.domain.exception.DomainException;
import com.ceiba.agendamiento.domain.model.Appointment;
import com.ceiba.agendamiento.domain.port.AppointmentRepositoryPort;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;

public class IdempotentAppointmentUseCase {

    private static final String RESERVE_OPERATION = "RESERVE_APPOINTMENT";
    private static final String CANCEL_OPERATION = "CANCEL_APPOINTMENT";
    private static final String RESCHEDULE_OPERATION = "RESCHEDULE_APPOINTMENT";

    private final IdempotencyService idempotencyService;
    private final ReserveAppointmentUseCase reserveAppointmentUseCase;
    private final CancelAppointmentUseCase cancelAppointmentUseCase;
    private final RescheduleAppointmentUseCase rescheduleAppointmentUseCase;
    private final AppointmentRepositoryPort appointmentRepository;

    public IdempotentAppointmentUseCase(IdempotencyService idempotencyService,
                                        ReserveAppointmentUseCase reserveAppointmentUseCase,
                                        CancelAppointmentUseCase cancelAppointmentUseCase,
                                        RescheduleAppointmentUseCase rescheduleAppointmentUseCase,
                                        AppointmentRepositoryPort appointmentRepository) {
        this.idempotencyService = Objects.requireNonNull(idempotencyService, "idempotencyService es obligatorio.");
        this.reserveAppointmentUseCase = Objects.requireNonNull(reserveAppointmentUseCase, "reserveAppointmentUseCase es obligatorio.");
        this.cancelAppointmentUseCase = Objects.requireNonNull(cancelAppointmentUseCase, "cancelAppointmentUseCase es obligatorio.");
        this.rescheduleAppointmentUseCase = Objects.requireNonNull(rescheduleAppointmentUseCase, "rescheduleAppointmentUseCase es obligatorio.");
        this.appointmentRepository = Objects.requireNonNull(appointmentRepository, "appointmentRepository es obligatorio.");
    }

    public Appointment reserve(String idempotencyKey, ReserveAppointmentCommand command) {
        Objects.requireNonNull(command, "command es obligatorio.");
        return idempotencyService.execute(idempotencyKey, RESERVE_OPERATION, hashReserve(command),
                () -> reserveAppointmentUseCase.execute(command), Appointment::id, this::findAppointment);
    }

    public Appointment cancel(String idempotencyKey, String appointmentId) {
        return idempotencyService.execute(idempotencyKey, CANCEL_OPERATION, hashCancel(appointmentId),
                () -> cancelAppointmentUseCase.execute(appointmentId), Appointment::id, this::findAppointment);
    }

    public Appointment reschedule(String idempotencyKey, RescheduleAppointmentCommand command) {
        Objects.requireNonNull(command, "command es obligatorio.");
        return idempotencyService.execute(idempotencyKey, RESCHEDULE_OPERATION, hashReschedule(command),
                () -> rescheduleAppointmentUseCase.execute(command), Appointment::id, this::findAppointment);
    }

    private Appointment findAppointment(String appointmentId) {
        return appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new DomainException(DomainErrorCode.APPOINTMENT_NOT_FOUND, "La cita no existe."));
    }

    private static String hashReserve(ReserveAppointmentCommand command) {
        return sha256(RESERVE_OPERATION + "|" + command.patientId() + "|" + command.doctorId() + "|" + command.scheduledAt());
    }

    private static String hashCancel(String appointmentId) {
        return sha256(CANCEL_OPERATION + "|" + appointmentId);
    }

    private static String hashReschedule(RescheduleAppointmentCommand command) {
        return sha256(RESCHEDULE_OPERATION + "|" + command.appointmentId() + "|" + command.newScheduledAt());
    }

    private static String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 no esta disponible.", exception);
        }
    }
}
