package com.ceiba.agendamiento.domain.port;

import com.ceiba.agendamiento.domain.model.Doctor;

import java.util.List;
import java.util.Optional;

public interface DoctorRepositoryPort {

    Doctor save(Doctor doctor);

    Optional<Doctor> findById(String id);

    List<Doctor> findAll();
}