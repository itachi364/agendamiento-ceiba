package com.ceiba.agendamiento.infrastructure.config;

import com.ceiba.agendamiento.application.service.AppointmentBookingValidator;
import com.ceiba.agendamiento.application.service.IdempotencyService;
import com.ceiba.agendamiento.application.usecase.CancelAppointmentUseCase;
import com.ceiba.agendamiento.application.usecase.GetAppointmentUseCase;
import com.ceiba.agendamiento.application.usecase.GetDoctorAvailabilityUseCase;
import com.ceiba.agendamiento.application.usecase.GetDoctorUseCase;
import com.ceiba.agendamiento.application.usecase.GetPatientByDocumentUseCase;
import com.ceiba.agendamiento.application.usecase.GetPatientUseCase;
import com.ceiba.agendamiento.application.usecase.IdempotentAppointmentUseCase;
import com.ceiba.agendamiento.application.usecase.ListAppointmentsUseCase;
import com.ceiba.agendamiento.application.usecase.ListDoctorsUseCase;
import com.ceiba.agendamiento.application.usecase.RegisterDoctorUseCase;
import com.ceiba.agendamiento.application.usecase.RegisterPatientUseCase;
import com.ceiba.agendamiento.application.usecase.RescheduleAppointmentUseCase;
import com.ceiba.agendamiento.application.usecase.ReserveAppointmentUseCase;
import com.ceiba.agendamiento.domain.policy.AppointmentConflictPolicy;
import com.ceiba.agendamiento.domain.policy.PenaltyPolicy;
import com.ceiba.agendamiento.domain.policy.SchedulePolicy;
import com.ceiba.agendamiento.domain.port.AppointmentRepositoryPort;
import com.ceiba.agendamiento.domain.port.DoctorRepositoryPort;
import com.ceiba.agendamiento.domain.port.HolidayProviderPort;
import com.ceiba.agendamiento.domain.port.IdGeneratorPort;
import com.ceiba.agendamiento.domain.port.IdempotencyRepositoryPort;
import com.ceiba.agendamiento.domain.port.PatientRepositoryPort;
import com.ceiba.agendamiento.domain.port.PenaltyRepositoryPort;
import com.ceiba.agendamiento.infrastructure.persistence.memory.InMemoryAppointmentRepositoryAdapter;
import com.ceiba.agendamiento.infrastructure.persistence.memory.InMemoryDoctorRepositoryAdapter;
import com.ceiba.agendamiento.infrastructure.persistence.memory.InMemoryIdempotencyRepositoryAdapter;
import com.ceiba.agendamiento.infrastructure.persistence.memory.InMemoryPatientRepositoryAdapter;
import com.ceiba.agendamiento.infrastructure.persistence.memory.InMemoryPenaltyRepositoryAdapter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.Duration;
import java.util.UUID;

@Configuration
public class ApplicationUseCaseConfiguration {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    IdGeneratorPort idGeneratorPort() {
        return () -> UUID.randomUUID().toString();
    }

    @Bean
    @ConditionalOnMissingBean(HolidayProviderPort.class)
    HolidayProviderPort holidayProviderPort() {
        return date -> false;
    }

    @Bean
    @ConditionalOnProperty(name = "app.persistence.type", havingValue = "memory", matchIfMissing = true)
    DoctorRepositoryPort doctorRepositoryPort() {
        return new InMemoryDoctorRepositoryAdapter();
    }

    @Bean
    @ConditionalOnProperty(name = "app.persistence.type", havingValue = "memory", matchIfMissing = true)
    PatientRepositoryPort patientRepositoryPort() {
        return new InMemoryPatientRepositoryAdapter();
    }

    @Bean
    @ConditionalOnProperty(name = "app.persistence.type", havingValue = "memory", matchIfMissing = true)
    AppointmentRepositoryPort appointmentRepositoryPort() {
        return new InMemoryAppointmentRepositoryAdapter();
    }

    @Bean
    @ConditionalOnProperty(name = "app.persistence.type", havingValue = "memory", matchIfMissing = true)
    PenaltyRepositoryPort penaltyRepositoryPort() {
        return new InMemoryPenaltyRepositoryAdapter();
    }

    @Bean
    @ConditionalOnProperty(name = "app.persistence.type", havingValue = "memory", matchIfMissing = true)
    IdempotencyRepositoryPort idempotencyRepositoryPort() {
        return new InMemoryIdempotencyRepositoryAdapter();
    }

    @Bean
    SchedulePolicy schedulePolicy(HolidayProviderPort holidayProviderPort) {
        return new SchedulePolicy(holidayProviderPort);
    }

    @Bean
    PenaltyPolicy penaltyPolicy(PenaltyRepositoryPort penaltyRepositoryPort, Clock clock) {
        return new PenaltyPolicy(penaltyRepositoryPort, clock);
    }

    @Bean
    AppointmentConflictPolicy appointmentConflictPolicy(AppointmentRepositoryPort appointmentRepositoryPort) {
        return new AppointmentConflictPolicy(appointmentRepositoryPort);
    }

    @Bean
    AppointmentBookingValidator appointmentBookingValidator(DoctorRepositoryPort doctorRepositoryPort,
                                                            PatientRepositoryPort patientRepositoryPort,
                                                            SchedulePolicy schedulePolicy,
                                                            AppointmentConflictPolicy appointmentConflictPolicy,
                                                            PenaltyPolicy penaltyPolicy) {
        return new AppointmentBookingValidator(doctorRepositoryPort, patientRepositoryPort, schedulePolicy,
                appointmentConflictPolicy, penaltyPolicy);
    }

    @Bean
    RegisterDoctorUseCase registerDoctorUseCase(DoctorRepositoryPort doctorRepositoryPort, IdGeneratorPort idGeneratorPort) {
        return new RegisterDoctorUseCase(doctorRepositoryPort, idGeneratorPort);
    }

    @Bean
    ListDoctorsUseCase listDoctorsUseCase(DoctorRepositoryPort doctorRepositoryPort) {
        return new ListDoctorsUseCase(doctorRepositoryPort);
    }

    @Bean
    GetDoctorUseCase getDoctorUseCase(DoctorRepositoryPort doctorRepositoryPort) {
        return new GetDoctorUseCase(doctorRepositoryPort);
    }

    @Bean
    RegisterPatientUseCase registerPatientUseCase(PatientRepositoryPort patientRepositoryPort,
                                                  IdGeneratorPort idGeneratorPort,
                                                  Clock clock) {
        return new RegisterPatientUseCase(patientRepositoryPort, idGeneratorPort, clock);
    }

    @Bean
    GetPatientUseCase getPatientUseCase(PatientRepositoryPort patientRepositoryPort) {
        return new GetPatientUseCase(patientRepositoryPort);
    }

    @Bean
    GetPatientByDocumentUseCase getPatientByDocumentUseCase(PatientRepositoryPort patientRepositoryPort) {
        return new GetPatientByDocumentUseCase(patientRepositoryPort);
    }

    @Bean
    ReserveAppointmentUseCase reserveAppointmentUseCase(AppointmentRepositoryPort appointmentRepositoryPort,
                                                        IdGeneratorPort idGeneratorPort,
                                                        AppointmentBookingValidator appointmentBookingValidator,
                                                        Clock clock) {
        return new ReserveAppointmentUseCase(appointmentRepositoryPort, idGeneratorPort, appointmentBookingValidator, clock);
    }

    @Bean
    CancelAppointmentUseCase cancelAppointmentUseCase(AppointmentRepositoryPort appointmentRepositoryPort,
                                                      PenaltyRepositoryPort penaltyRepositoryPort,
                                                      IdGeneratorPort idGeneratorPort,
                                                      Clock clock) {
        return new CancelAppointmentUseCase(appointmentRepositoryPort, penaltyRepositoryPort, idGeneratorPort, clock);
    }

    @Bean
    RescheduleAppointmentUseCase rescheduleAppointmentUseCase(AppointmentRepositoryPort appointmentRepositoryPort,
                                                              CancelAppointmentUseCase cancelAppointmentUseCase,
                                                              AppointmentBookingValidator appointmentBookingValidator,
                                                              IdGeneratorPort idGeneratorPort,
                                                              Clock clock) {
        return new RescheduleAppointmentUseCase(appointmentRepositoryPort, cancelAppointmentUseCase,
                appointmentBookingValidator, idGeneratorPort, clock);
    }

    @Bean
    GetAppointmentUseCase getAppointmentUseCase(AppointmentRepositoryPort appointmentRepositoryPort) {
        return new GetAppointmentUseCase(appointmentRepositoryPort);
    }

    @Bean
    ListAppointmentsUseCase listAppointmentsUseCase(AppointmentRepositoryPort appointmentRepositoryPort) {
        return new ListAppointmentsUseCase(appointmentRepositoryPort);
    }

    @Bean
    GetDoctorAvailabilityUseCase getDoctorAvailabilityUseCase(DoctorRepositoryPort doctorRepositoryPort,
                                                              AppointmentRepositoryPort appointmentRepositoryPort,
                                                              SchedulePolicy schedulePolicy) {
        return new GetDoctorAvailabilityUseCase(doctorRepositoryPort, appointmentRepositoryPort, schedulePolicy);
    }

    @Bean
    IdempotencyService idempotencyService(IdempotencyRepositoryPort idempotencyRepositoryPort, Clock clock) {
        return new IdempotencyService(idempotencyRepositoryPort, clock, Duration.ofHours(24));
    }

    @Bean
    IdempotentAppointmentUseCase idempotentAppointmentUseCase(IdempotencyService idempotencyService,
                                                              ReserveAppointmentUseCase reserveAppointmentUseCase,
                                                              CancelAppointmentUseCase cancelAppointmentUseCase,
                                                              RescheduleAppointmentUseCase rescheduleAppointmentUseCase,
                                                              AppointmentRepositoryPort appointmentRepositoryPort) {
        return new IdempotentAppointmentUseCase(idempotencyService, reserveAppointmentUseCase, cancelAppointmentUseCase,
                rescheduleAppointmentUseCase, appointmentRepositoryPort);
    }
}