package com.ceiba.agendamiento.api.controller;

import com.ceiba.agendamiento.api.dto.AppointmentResponse;
import com.ceiba.agendamiento.api.dto.CreateAppointmentRequest;
import com.ceiba.agendamiento.api.dto.RescheduleAppointmentRequest;
import com.ceiba.agendamiento.api.mapper.AppointmentApiMapper;
import com.ceiba.agendamiento.application.usecase.GetAppointmentUseCase;
import com.ceiba.agendamiento.application.usecase.IdempotentAppointmentUseCase;
import com.ceiba.agendamiento.application.usecase.ListAppointmentsQuery;
import com.ceiba.agendamiento.application.usecase.ListAppointmentsUseCase;
import com.ceiba.agendamiento.domain.model.AppointmentStatus;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {

    private final IdempotentAppointmentUseCase idempotentAppointmentUseCase;
    private final GetAppointmentUseCase getAppointmentUseCase;
    private final ListAppointmentsUseCase listAppointmentsUseCase;

    public AppointmentController(IdempotentAppointmentUseCase idempotentAppointmentUseCase,
                                 GetAppointmentUseCase getAppointmentUseCase,
                                 ListAppointmentsUseCase listAppointmentsUseCase) {
        this.idempotentAppointmentUseCase = idempotentAppointmentUseCase;
        this.getAppointmentUseCase = getAppointmentUseCase;
        this.listAppointmentsUseCase = listAppointmentsUseCase;
    }

    @PostMapping
    public ResponseEntity<AppointmentResponse> create(@RequestHeader("Idempotency-Key") String idempotencyKey,
                                                      @Valid @RequestBody CreateAppointmentRequest request) {
        AppointmentResponse response = AppointmentApiMapper.toResponse(
                idempotentAppointmentUseCase.reserve(idempotencyKey, AppointmentApiMapper.toCommand(request)));
        return ResponseEntity.created(URI.create("/api/appointments/" + response.id())).body(response);
    }

    @GetMapping("/{id}")
    public AppointmentResponse getById(@PathVariable String id) {
        return AppointmentApiMapper.toResponse(getAppointmentUseCase.execute(id));
    }

    @GetMapping
    public List<AppointmentResponse> list(@RequestParam(required = false) String doctorId,
                                          @RequestParam(required = false) String patientId,
                                          @RequestParam(required = false) AppointmentStatus status,
                                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        ListAppointmentsQuery query = new ListAppointmentsQuery(doctorId, patientId, status, startOfDay(startDate), endOfDay(endDate));
        return listAppointmentsUseCase.execute(query).stream()
                .map(AppointmentApiMapper::toResponse)
                .toList();
    }

    @PatchMapping("/{id}/cancel")
    public AppointmentResponse cancel(@RequestHeader("Idempotency-Key") String idempotencyKey,
                                      @PathVariable String id) {
        return AppointmentApiMapper.toResponse(idempotentAppointmentUseCase.cancel(idempotencyKey, id));
    }

    @PostMapping("/{id}/reschedule")
    public ResponseEntity<AppointmentResponse> reschedule(@RequestHeader("Idempotency-Key") String idempotencyKey,
                                                          @PathVariable String id,
                                                          @Valid @RequestBody RescheduleAppointmentRequest request) {
        AppointmentResponse response = AppointmentApiMapper.toResponse(
                idempotentAppointmentUseCase.reschedule(idempotencyKey, AppointmentApiMapper.toCommand(id, request)));
        return ResponseEntity.created(URI.create("/api/appointments/" + response.id())).body(response);
    }

    private static LocalDateTime startOfDay(LocalDate date) {
        return date == null ? null : date.atStartOfDay();
    }

    private static LocalDateTime endOfDay(LocalDate date) {
        return date == null ? null : date.atTime(LocalTime.MAX);
    }
}