package com.ceiba.agendamiento.application.usecase;

import com.ceiba.agendamiento.domain.model.Doctor;
import com.ceiba.agendamiento.domain.port.DoctorRepositoryPort;
import com.ceiba.agendamiento.domain.port.IdGeneratorPort;

import java.util.Objects;

public class RegisterDoctorUseCase {

    private final DoctorRepositoryPort doctorRepository;
    private final IdGeneratorPort idGenerator;

    public RegisterDoctorUseCase(DoctorRepositoryPort doctorRepository, IdGeneratorPort idGenerator) {
        this.doctorRepository = Objects.requireNonNull(doctorRepository, "doctorRepository es obligatorio.");
        this.idGenerator = Objects.requireNonNull(idGenerator, "idGenerator es obligatorio.");
    }

    public Doctor execute(RegisterDoctorCommand command) {
        Objects.requireNonNull(command, "command es obligatorio.");
        Doctor doctor = new Doctor(idGenerator.newId(), command.fullName(), command.specialty(), command.phone(), command.email());
        return doctorRepository.save(doctor);
    }
}