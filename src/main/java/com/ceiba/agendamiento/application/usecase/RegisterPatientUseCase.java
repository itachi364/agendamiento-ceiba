package com.ceiba.agendamiento.application.usecase;

import com.ceiba.agendamiento.domain.exception.DomainErrorCode;
import com.ceiba.agendamiento.domain.exception.DomainException;
import com.ceiba.agendamiento.domain.model.Patient;
import com.ceiba.agendamiento.domain.port.IdGeneratorPort;
import com.ceiba.agendamiento.domain.port.PatientRepositoryPort;

import java.time.Clock;
import java.util.Objects;

public class RegisterPatientUseCase {

    private final PatientRepositoryPort patientRepository;
    private final IdGeneratorPort idGenerator;
    private final Clock clock;

    public RegisterPatientUseCase(PatientRepositoryPort patientRepository, IdGeneratorPort idGenerator, Clock clock) {
        this.patientRepository = Objects.requireNonNull(patientRepository, "patientRepository es obligatorio.");
        this.idGenerator = Objects.requireNonNull(idGenerator, "idGenerator es obligatorio.");
        this.clock = Objects.requireNonNull(clock, "clock es obligatorio.");
    }

    public Patient execute(RegisterPatientCommand command) {
        Objects.requireNonNull(command, "command es obligatorio.");
        if (patientRepository.existsByIdentityDocument(command.identityDocument())) {
            throw new DomainException(DomainErrorCode.DUPLICATE_PATIENT_DOCUMENT, "Ya existe un paciente con el documento indicado.");
        }
        Patient patient = Patient.create(idGenerator.newId(), command.fullName(), command.identityDocument(),
                command.phone(), command.email(), command.birthDate(), clock);
        return patientRepository.save(patient);
    }
}