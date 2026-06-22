package com.ceiba.agendamiento.application.usecase;

import com.ceiba.agendamiento.domain.exception.DomainErrorCode;
import com.ceiba.agendamiento.domain.exception.DomainException;
import com.ceiba.agendamiento.domain.model.Patient;
import com.ceiba.agendamiento.domain.port.PatientRepositoryPort;

import java.util.Objects;

public class GetPatientUseCase {

    private final PatientRepositoryPort patientRepository;

    public GetPatientUseCase(PatientRepositoryPort patientRepository) {
        this.patientRepository = Objects.requireNonNull(patientRepository, "patientRepository es obligatorio.");
    }

    public Patient execute(String id) {
        if (id == null || id.isBlank()) {
            throw new DomainException(DomainErrorCode.PATIENT_NOT_FOUND, "El paciente no existe.");
        }
        return patientRepository.findById(id)
                .orElseThrow(() -> new DomainException(DomainErrorCode.PATIENT_NOT_FOUND, "El paciente no existe."));
    }
}