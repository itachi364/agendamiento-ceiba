package com.ceiba.agendamiento.infrastructure.persistence.memory;

import com.ceiba.agendamiento.domain.model.Patient;
import com.ceiba.agendamiento.domain.port.PatientRepositoryPort;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryPatientRepositoryAdapter implements PatientRepositoryPort {

    private final Map<String, Patient> patients = new ConcurrentHashMap<>();
    private final Map<String, String> patientIdsByDocument = new ConcurrentHashMap<>();

    @Override
    public Patient save(Patient patient) {
        patients.put(patient.id(), patient);
        patientIdsByDocument.put(patient.identityDocument(), patient.id());
        return patient;
    }

    @Override
    public Optional<Patient> findById(String id) {
        return Optional.ofNullable(patients.get(id));
    }

    @Override
    public Optional<Patient> findByIdentityDocument(String identityDocument) {
        return Optional.ofNullable(patientIdsByDocument.get(identityDocument)).flatMap(this::findById);
    }

    @Override
    public boolean existsByIdentityDocument(String identityDocument) {
        return patientIdsByDocument.containsKey(identityDocument);
    }
}