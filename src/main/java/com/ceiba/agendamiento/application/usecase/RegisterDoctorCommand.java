package com.ceiba.agendamiento.application.usecase;

public record RegisterDoctorCommand(
        String fullName,
        String specialty,
        String phone,
        String email
) {
}