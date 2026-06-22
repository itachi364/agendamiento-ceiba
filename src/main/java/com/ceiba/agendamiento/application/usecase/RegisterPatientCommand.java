package com.ceiba.agendamiento.application.usecase;

import java.time.LocalDate;

public record RegisterPatientCommand(
        String fullName,
        String identityDocument,
        String phone,
        String email,
        LocalDate birthDate
) {
}