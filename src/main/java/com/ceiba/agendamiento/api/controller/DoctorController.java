package com.ceiba.agendamiento.api.controller;

import com.ceiba.agendamiento.api.dto.AvailabilitySlotResponse;
import com.ceiba.agendamiento.api.dto.CreateDoctorRequest;
import com.ceiba.agendamiento.api.dto.DoctorResponse;
import com.ceiba.agendamiento.api.mapper.AppointmentApiMapper;
import com.ceiba.agendamiento.api.mapper.DoctorApiMapper;
import com.ceiba.agendamiento.application.usecase.DoctorAvailabilityQuery;
import com.ceiba.agendamiento.application.usecase.GetDoctorAvailabilityUseCase;
import com.ceiba.agendamiento.application.usecase.GetDoctorUseCase;
import com.ceiba.agendamiento.application.usecase.ListDoctorsUseCase;
import com.ceiba.agendamiento.application.usecase.RegisterDoctorUseCase;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/doctors")
public class DoctorController {

    private final RegisterDoctorUseCase registerDoctorUseCase;
    private final ListDoctorsUseCase listDoctorsUseCase;
    private final GetDoctorUseCase getDoctorUseCase;
    private final GetDoctorAvailabilityUseCase getDoctorAvailabilityUseCase;

    public DoctorController(RegisterDoctorUseCase registerDoctorUseCase,
                            ListDoctorsUseCase listDoctorsUseCase,
                            GetDoctorUseCase getDoctorUseCase,
                            GetDoctorAvailabilityUseCase getDoctorAvailabilityUseCase) {
        this.registerDoctorUseCase = registerDoctorUseCase;
        this.listDoctorsUseCase = listDoctorsUseCase;
        this.getDoctorUseCase = getDoctorUseCase;
        this.getDoctorAvailabilityUseCase = getDoctorAvailabilityUseCase;
    }

    @PostMapping
    public ResponseEntity<DoctorResponse> create(@Valid @RequestBody CreateDoctorRequest request) {
        DoctorResponse response = DoctorApiMapper.toResponse(registerDoctorUseCase.execute(DoctorApiMapper.toCommand(request)));
        return ResponseEntity.created(URI.create("/api/doctors/" + response.id())).body(response);
    }

    @GetMapping
    public List<DoctorResponse> list() {
        return listDoctorsUseCase.execute().stream()
                .map(DoctorApiMapper::toResponse)
                .toList();
    }

    @GetMapping("/{id}")
    public DoctorResponse getById(@PathVariable String id) {
        return DoctorApiMapper.toResponse(getDoctorUseCase.execute(id));
    }

    @GetMapping("/{doctorId}/availability")
    public List<AvailabilitySlotResponse> availability(@PathVariable String doctorId,
                                                       @RequestParam LocalDate startDate,
                                                       @RequestParam LocalDate endDate) {
        return getDoctorAvailabilityUseCase.execute(new DoctorAvailabilityQuery(doctorId, startDate, endDate)).stream()
                .map(AppointmentApiMapper::toAvailabilityResponse)
                .toList();
    }
}