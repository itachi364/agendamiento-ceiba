package com.ceiba.agendamiento.infrastructure.seed;

import com.ceiba.agendamiento.domain.model.Doctor;
import com.ceiba.agendamiento.domain.port.DoctorRepositoryPort;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class InitialDoctorSeederTest {

    @Test
    void createsInitialDoctorsWhenTheyDoNotExist() {
        InMemoryDoctorRepository repository = new InMemoryDoctorRepository();
        InitialDoctorSeeder seeder = new InitialDoctorSeeder(repository);

        seeder.run(null);

        assertThat(repository.findAll())
                .extracting(Doctor::fullName)
                .containsExactly("Dra. Maria Gonzalez", "Dr. Carlos Ruiz", "Dra. Ana Lopez");
    }

    @Test
    void doesNotDuplicateInitialDoctorsWhenExecutedMoreThanOnce() {
        InMemoryDoctorRepository repository = new InMemoryDoctorRepository();
        InitialDoctorSeeder seeder = new InitialDoctorSeeder(repository);

        seeder.run(null);
        seeder.run(null);

        assertThat(repository.findAll()).hasSize(3);
        assertThat(repository.savedIds()).containsExactly(
                InitialDoctorSeeder.MARIA_GONZALEZ_ID,
                InitialDoctorSeeder.CARLOS_RUIZ_ID,
                InitialDoctorSeeder.ANA_LOPEZ_ID
        );
    }

    @Test
    void doesNotOverwriteExistingSeedDoctor() {
        InMemoryDoctorRepository repository = new InMemoryDoctorRepository();
        Doctor existing = new Doctor(InitialDoctorSeeder.MARIA_GONZALEZ_ID, "Dra. Maria Existente", "Cardiologia", null, null);
        repository.save(existing);
        InitialDoctorSeeder seeder = new InitialDoctorSeeder(repository);

        seeder.run(null);

        assertThat(repository.findById(InitialDoctorSeeder.MARIA_GONZALEZ_ID)).contains(existing);
        assertThat(repository.findAll()).hasSize(3);
    }

    private static final class InMemoryDoctorRepository implements DoctorRepositoryPort {
        private final Map<String, Doctor> doctors = new LinkedHashMap<>();
        private final List<String> savedIds = new ArrayList<>();

        @Override
        public Doctor save(Doctor doctor) {
            doctors.put(doctor.id(), doctor);
            savedIds.add(doctor.id());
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

        private List<String> savedIds() {
            return new ArrayList<>(savedIds);
        }
    }
}