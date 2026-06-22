package com.ceiba.agendamiento.application.usecase;

import com.ceiba.agendamiento.domain.model.Patient;
import com.ceiba.agendamiento.domain.port.PatientRepositoryPort;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class InMemoryPatientRepository implements PatientRepositoryPort {

    private final Map<String, Patient> patientsById = new HashMap<>();
    private final Map<String, Patient> patientsByDocument = new HashMap<>();

    @Override
    public Patient save(Patient patient) {
        patientsById.put(patient.id(), patient);
        patientsByDocument.put(patient.identityDocument(), patient);
        return patient;
    }

    @Override
    public Optional<Patient> findById(String id) {
        return Optional.ofNullable(patientsById.get(id));
    }

    @Override
    public Optional<Patient> findByIdentityDocument(String identityDocument) {
        return Optional.ofNullable(patientsByDocument.get(identityDocument));
    }

    @Override
    public boolean existsByIdentityDocument(String identityDocument) {
        return patientsByDocument.containsKey(identityDocument);
    }
}