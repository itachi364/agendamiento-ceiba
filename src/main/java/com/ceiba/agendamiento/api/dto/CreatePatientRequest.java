package com.ceiba.agendamiento.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreatePatientRequest(
        @NotBlank(message = "El nombre completo del paciente es obligatorio.")
        @Size(min = 3, max = 100, message = "El nombre completo del paciente debe tener entre 3 y 100 caracteres.")
        String fullName,

        @NotBlank(message = "El documento de identidad es obligatorio.")
        @Size(min = 7, message = "El documento de identidad debe tener minimo 7 caracteres.")
        String identityDocument,

        @NotBlank(message = "El telefono del paciente es obligatorio.")
        @Pattern(regexp = ".*\\d(?:.*\\d){6,}.*", message = "El telefono debe contener minimo 7 digitos.")
        String phone,

        @NotBlank(message = "El email del paciente es obligatorio.")
        @Email(message = "El email del paciente debe ser valido.")
        String email,

        LocalDate birthDate
) {
}