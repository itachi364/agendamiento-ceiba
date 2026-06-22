package com.ceiba.agendamiento.application.usecase;

import com.ceiba.agendamiento.domain.exception.DomainErrorCode;
import com.ceiba.agendamiento.domain.exception.DomainException;
import com.ceiba.agendamiento.domain.model.Patient;
import com.ceiba.agendamiento.domain.port.PatientRepositoryPort;

import java.util.Objects;

public class GetPatientByDocumentUseCase {

    private final PatientRepositoryPort patientRepository;

    public GetPatientByDocumentUseCase(PatientRepositoryPort patientRepository) {
        this.patientRepository = Objects.requireNonNull(patientRepository, "patientRepository es obligatorio.");
    }

    public Patient execute(String identityDocument) {
        if (identityDocument == null || identityDocument.isBlank()) {
            throw new DomainException(DomainErrorCode.PATIENT_NOT_FOUND, "El paciente no existe.");
        }
        return patientRepository.findByIdentityDocument(identityDocument)
                .orElseThrow(() -> new DomainException(DomainErrorCode.PATIENT_NOT_FOUND, "El paciente no existe."));
    }
}