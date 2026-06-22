package com.ceiba.agendamiento.infrastructure.persistence.memory;

import com.ceiba.agendamiento.domain.model.Doctor;
import com.ceiba.agendamiento.domain.port.DoctorRepositoryPort;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryDoctorRepositoryAdapter implements DoctorRepositoryPort {

    private final Map<String, Doctor> doctors = new ConcurrentHashMap<>();

    @Override
    public Doctor save(Doctor doctor) {
        doctors.put(doctor.id(), doctor);
        return doctor;
    }

    @Override
    public Optional<Doctor> findById(String id) {
        return Optional.ofNullable(doctors.get(id));
    }

    @Override
    public List<Doctor> findAll() {
        return new ArrayList<>(doctors.values());
    }
}