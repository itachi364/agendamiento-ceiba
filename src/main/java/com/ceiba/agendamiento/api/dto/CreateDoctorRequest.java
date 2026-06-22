package com.ceiba.agendamiento.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateDoctorRequest(
        @NotBlank(message = "El nombre completo del medico es obligatorio.")
        @Size(min = 3, max = 100, message = "El nombre completo del medico debe tener entre 3 y 100 caracteres.")
        String fullName,

        @NotBlank(message = "La especialidad del medico es obligatoria.")
        String specialty,

        @Pattern(regexp = "^$|.*\\d(?:.*\\d){6,}.*", message = "El telefono debe contener minimo 7 digitos.")
        String phone,

        @Email(message = "El email del medico debe ser valido.")
        String email
) {
}