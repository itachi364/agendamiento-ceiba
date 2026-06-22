package com.ceiba.agendamiento.domain.port;

import com.ceiba.agendamiento.domain.model.Patient;

import java.util.Optional;

public interface PatientRepositoryPort {

    Patient save(Patient patient);

    Optional<Patient> findById(String id);

    Optional<Patient> findByIdentityDocument(String identityDocument);

    boolean existsByIdentityDocument(String identityDocument);
}