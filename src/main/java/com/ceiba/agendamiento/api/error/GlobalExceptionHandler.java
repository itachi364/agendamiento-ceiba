package com.ceiba.agendamiento.api.error;

import com.ceiba.agendamiento.api.dto.ErrorResponse;
import com.ceiba.agendamiento.domain.exception.DomainErrorCode;
import com.ceiba.agendamiento.domain.exception.DomainException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final String INVALID_REQUEST = "INVALID_REQUEST";
    private static final Map<String, HttpStatus> DOMAIN_STATUS = Map.ofEntries(
            Map.entry(DomainErrorCode.DOCTOR_NOT_FOUND, HttpStatus.NOT_FOUND),
            Map.entry(DomainErrorCode.PATIENT_NOT_FOUND, HttpStatus.NOT_FOUND),
            Map.entry(DomainErrorCode.APPOINTMENT_NOT_FOUND, HttpStatus.NOT_FOUND),
            Map.entry(DomainErrorCode.DUPLICATE_PATIENT_DOCUMENT, HttpStatus.CONFLICT),
            Map.entry(DomainErrorCode.DOCTOR_SLOT_CONFLICT, HttpStatus.CONFLICT),
            Map.entry(DomainErrorCode.PATIENT_SLOT_CONFLICT, HttpStatus.CONFLICT),
            Map.entry(DomainErrorCode.PATIENT_BLOCKED_BY_PENALTIES, HttpStatus.CONFLICT),
            Map.entry(DomainErrorCode.IDEMPOTENCY_PAYLOAD_CONFLICT, HttpStatus.CONFLICT),
            Map.entry(DomainErrorCode.IDEMPOTENCY_IN_PROGRESS, HttpStatus.CONFLICT),
            Map.entry(DomainErrorCode.INVALID_DOCTOR, HttpStatus.BAD_REQUEST),
            Map.entry(DomainErrorCode.INVALID_PATIENT, HttpStatus.BAD_REQUEST),
            Map.entry(DomainErrorCode.INVALID_APPOINTMENT, HttpStatus.BAD_REQUEST),
            Map.entry(DomainErrorCode.INVALID_PENALTY, HttpStatus.BAD_REQUEST),
            Map.entry(DomainErrorCode.INVALID_SCHEDULE_SLOT, HttpStatus.BAD_REQUEST),
            Map.entry(DomainErrorCode.INVALID_IDEMPOTENCY, HttpStatus.BAD_REQUEST),
            Map.entry(DomainErrorCode.APPOINTMENT_ALREADY_CANCELLED, HttpStatus.CONFLICT)
    );

    private final Clock clock;

    public GlobalExceptionHandler(Clock clock) {
        this.clock = clock;
    }

    @ExceptionHandler(DomainException.class)
    public ResponseEntity<ErrorResponse> handleDomain(DomainException exception, HttpServletRequest request) {
        HttpStatus status = DOMAIN_STATUS.getOrDefault(exception.code(), HttpStatus.BAD_REQUEST);
        return build(status, exception.code(), exception.getMessage(), request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException exception, HttpServletRequest request) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getDefaultMessage())
                .findFirst()
                .orElse("La solicitud no es valida.");
        return build(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", message, request);
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<ErrorResponse> handleMissingHeader(MissingRequestHeaderException exception, HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, "MISSING_REQUIRED_HEADER", "Falta un header obligatorio.", request);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> handleMissingParameter(MissingServletRequestParameterException exception, HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, "MISSING_REQUIRED_PARAMETER", "Falta un parametro obligatorio.", request);
    }

    @ExceptionHandler({MethodArgumentTypeMismatchException.class, HttpMessageNotReadableException.class})
    public ResponseEntity<ErrorResponse> handleMalformedRequest(Exception exception, HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, INVALID_REQUEST, "La solicitud no tiene un formato valido.", request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception exception, HttpServletRequest request) {
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "UNEXPECTED_ERROR", "Unexpected error", request);
    }

    private ResponseEntity<ErrorResponse> build(HttpStatus status, String code, String message, HttpServletRequest request) {
        ErrorResponse response = new ErrorResponse(Instant.now(clock), status.value(), status.getReasonPhrase(), code, message, request.getRequestURI());
        return ResponseEntity.status(status).body(response);
    }
}