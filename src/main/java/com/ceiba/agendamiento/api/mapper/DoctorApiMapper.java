package com.ceiba.agendamiento.api.mapper;

import com.ceiba.agendamiento.api.dto.CreateDoctorRequest;
import com.ceiba.agendamiento.api.dto.DoctorResponse;
import com.ceiba.agendamiento.application.usecase.RegisterDoctorCommand;
import com.ceiba.agendamiento.domain.model.Doctor;

public final class DoctorApiMapper {

    private DoctorApiMapper() {
    }

    public static RegisterDoctorCommand toCommand(CreateDoctorRequest request) {
        return new RegisterDoctorCommand(request.fullName(), request.specialty(), request.phone(), request.email());
    }

    public static DoctorResponse toResponse(Doctor doctor) {
        return new DoctorResponse(doctor.id(), doctor.fullName(), doctor.specialty(), doctor.phone(), doctor.email());
    }
}