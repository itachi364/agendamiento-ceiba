package com.ceiba.agendamiento.application.usecase;

import com.ceiba.agendamiento.domain.model.Doctor;
import com.ceiba.agendamiento.domain.port.DoctorRepositoryPort;

import java.util.List;
import java.util.Objects;

public class ListDoctorsUseCase {

    private final DoctorRepositoryPort doctorRepository;

    public ListDoctorsUseCase(DoctorRepositoryPort doctorRepository) {
        this.doctorRepository = Objects.requireNonNull(doctorRepository, "doctorRepository es obligatorio.");
    }

    public List<Doctor> execute() {
        return doctorRepository.findAll();
    }
}