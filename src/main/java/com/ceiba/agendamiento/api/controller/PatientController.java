package com.ceiba.agendamiento.api.controller;

import com.ceiba.agendamiento.api.dto.CreatePatientRequest;
import com.ceiba.agendamiento.api.dto.PatientResponse;
import com.ceiba.agendamiento.api.mapper.PatientApiMapper;
import com.ceiba.agendamiento.application.usecase.GetPatientByDocumentUseCase;
import com.ceiba.agendamiento.application.usecase.GetPatientUseCase;
import com.ceiba.agendamiento.application.usecase.RegisterPatientUseCase;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/patients")
public class PatientController {

    private final RegisterPatientUseCase registerPatientUseCase;
    private final GetPatientUseCase getPatientUseCase;
    private final GetPatientByDocumentUseCase getPatientByDocumentUseCase;

    public PatientController(RegisterPatientUseCase registerPatientUseCase,
                             GetPatientUseCase getPatientUseCase,
                             GetPatientByDocumentUseCase getPatientByDocumentUseCase) {
        this.registerPatientUseCase = registerPatientUseCase;
        this.getPatientUseCase = getPatientUseCase;
        this.getPatientByDocumentUseCase = getPatientByDocumentUseCase;
    }

    @PostMapping
    public ResponseEntity<PatientResponse> create(@Valid @RequestBody CreatePatientRequest request) {
        PatientResponse response = PatientApiMapper.toResponse(registerPatientUseCase.execute(PatientApiMapper.toCommand(request)));
        return ResponseEntity.created(URI.create("/api/patients/" + response.id())).body(response);
    }

    @GetMapping("/{id}")
    public PatientResponse getById(@PathVariable String id) {
        return PatientApiMapper.toResponse(getPatientUseCase.execute(id));
    }

    @GetMapping("/by-document/{document}")
    public PatientResponse getByDocument(@PathVariable String document) {
        return PatientApiMapper.toResponse(getPatientByDocumentUseCase.execute(document));
    }
}