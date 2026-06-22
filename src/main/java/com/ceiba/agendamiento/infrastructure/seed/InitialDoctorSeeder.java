package com.ceiba.agendamiento.infrastructure.seed;

import com.ceiba.agendamiento.domain.model.Doctor;
import com.ceiba.agendamiento.domain.port.DoctorRepositoryPort;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

@Component
public class InitialDoctorSeeder implements ApplicationRunner {

    public static final String MARIA_GONZALEZ_ID = "seed-doctor-maria-gonzalez";
    public static final String CARLOS_RUIZ_ID = "seed-doctor-carlos-ruiz";
    public static final String ANA_LOPEZ_ID = "seed-doctor-ana-lopez";

    private static final List<Doctor> INITIAL_DOCTORS = List.of(
            new Doctor(MARIA_GONZALEZ_ID, "Dra. Maria Gonzalez", "Cardiologia", "5551001", "maria.gonzalez@medisalud.com"),
            new Doctor(CARLOS_RUIZ_ID, "Dr. Carlos Ruiz", "Pediatria", "5551002", "carlos.ruiz@medisalud.com"),
            new Doctor(ANA_LOPEZ_ID, "Dra. Ana Lopez", "Medicina general", "5551003", "ana.lopez@medisalud.com")
    );

    private final DoctorRepositoryPort doctorRepository;

    public InitialDoctorSeeder(DoctorRepositoryPort doctorRepository) {
        this.doctorRepository = Objects.requireNonNull(doctorRepository, "doctorRepository es obligatorio.");
    }

    @Override
    public void run(ApplicationArguments args) {
        INITIAL_DOCTORS.forEach(this::saveWhenMissing);
    }

    private void saveWhenMissing(Doctor doctor) {
        if (doctorRepository.findById(doctor.id()).isEmpty()) {
            doctorRepository.save(doctor);
        }
    }
}