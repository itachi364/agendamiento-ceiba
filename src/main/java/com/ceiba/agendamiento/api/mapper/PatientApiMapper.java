package com.ceiba.agendamiento.api.mapper;

import com.ceiba.agendamiento.api.dto.CreatePatientRequest;
import com.ceiba.agendamiento.api.dto.PatientResponse;
import com.ceiba.agendamiento.application.usecase.RegisterPatientCommand;
import com.ceiba.agendamiento.domain.model.Patient;

public final class PatientApiMapper {

    private PatientApiMapper() {
    }

    public static RegisterPatientCommand toCommand(CreatePatientRequest request) {
        return new RegisterPatientCommand(request.fullName(), request.identityDocument(), request.phone(), request.email(), request.birthDate());
    }

    public static PatientResponse toResponse(Patient patient) {
        return new PatientResponse(patient.id(), patient.fullName(), patient.identityDocument(), patient.phone(), patient.email(), patient.birthDate());
    }
}