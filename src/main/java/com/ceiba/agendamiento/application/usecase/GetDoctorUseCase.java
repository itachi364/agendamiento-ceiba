package com.ceiba.agendamiento.application.usecase;

import com.ceiba.agendamiento.domain.exception.DomainErrorCode;
import com.ceiba.agendamiento.domain.exception.DomainException;
import com.ceiba.agendamiento.domain.model.Doctor;
import com.ceiba.agendamiento.domain.port.DoctorRepositoryPort;

import java.util.Objects;

public class GetDoctorUseCase {

    private final DoctorRepositoryPort doctorRepository;

    public GetDoctorUseCase(DoctorRepositoryPort doctorRepository) {
        this.doctorRepository = Objects.requireNonNull(doctorRepository, "doctorRepository es obligatorio.");
    }

    public Doctor execute(String id) {
        if (id == null || id.isBlank()) {
            throw new DomainException(DomainErrorCode.DOCTOR_NOT_FOUND, "El medico no existe.");
        }
        return doctorRepository.findById(id)
                .orElseThrow(() -> new DomainException(DomainErrorCode.DOCTOR_NOT_FOUND, "El medico no existe."));
    }
}