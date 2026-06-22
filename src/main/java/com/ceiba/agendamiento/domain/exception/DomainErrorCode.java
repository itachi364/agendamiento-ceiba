package com.ceiba.agendamiento.domain.exception;

public final class DomainErrorCode {

    public static final String INVALID_DOCTOR = "INVALID_DOCTOR";
    public static final String INVALID_PATIENT = "INVALID_PATIENT";
    public static final String INVALID_APPOINTMENT = "INVALID_APPOINTMENT";
    public static final String INVALID_PENALTY = "INVALID_PENALTY";
    public static final String INVALID_SCHEDULE_SLOT = "INVALID_SCHEDULE_SLOT";
    public static final String APPOINTMENT_ALREADY_CANCELLED = "APPOINTMENT_ALREADY_CANCELLED";
    public static final String DOCTOR_NOT_FOUND = "DOCTOR_NOT_FOUND";
    public static final String PATIENT_NOT_FOUND = "PATIENT_NOT_FOUND";
    public static final String APPOINTMENT_NOT_FOUND = "APPOINTMENT_NOT_FOUND";
    public static final String DUPLICATE_PATIENT_DOCUMENT = "DUPLICATE_PATIENT_DOCUMENT";
    public static final String DOCTOR_SLOT_CONFLICT = "DOCTOR_SLOT_CONFLICT";
    public static final String PATIENT_SLOT_CONFLICT = "PATIENT_SLOT_CONFLICT";
    public static final String PATIENT_BLOCKED_BY_PENALTIES = "PATIENT_BLOCKED_BY_PENALTIES";
    public static final String INVALID_IDEMPOTENCY = "INVALID_IDEMPOTENCY";
    public static final String IDEMPOTENCY_PAYLOAD_CONFLICT = "IDEMPOTENCY_PAYLOAD_CONFLICT";
    public static final String IDEMPOTENCY_IN_PROGRESS = "IDEMPOTENCY_IN_PROGRESS";

    private DomainErrorCode() {
    }
}
