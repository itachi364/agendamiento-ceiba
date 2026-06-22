package com.ceiba.agendamiento.application.usecase;

import com.ceiba.agendamiento.domain.model.Doctor;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ListDoctorsUseCaseTest {

    @Test
    void listsDoctorsInRepositoryOrder() {
        InMemoryDoctorRepository repository = new InMemoryDoctorRepository();
        Doctor maria = new Doctor("doc-1", "Dra. Maria Gonzalez", "Cardiologia", null, null);
        Doctor carlos = new Doctor("doc-2", "Dr. Carlos Ruiz", "Pediatria", null, null);
        repository.save(maria);
        repository.save(carlos);

        assertThat(new ListDoctorsUseCase(repository).execute()).containsExactly(maria, carlos);
    }
}