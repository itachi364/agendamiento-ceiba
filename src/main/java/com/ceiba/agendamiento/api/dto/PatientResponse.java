package com.ceiba.agendamiento.api.dto;

import java.time.LocalDate;

public record PatientResponse(
        String id,
        String fullName,
        String identityDocument,
        String phone,
        String email,
        LocalDate birthDate
) {
}