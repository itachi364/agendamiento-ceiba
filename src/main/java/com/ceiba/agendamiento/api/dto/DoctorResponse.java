package com.ceiba.agendamiento.api.dto;

public record DoctorResponse(
        String id,
        String fullName,
        String specialty,
        String phone,
        String email
) {
}