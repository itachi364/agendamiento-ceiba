package com.ceiba.agendamiento.api.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ApiFlowTest {

    private static final AtomicInteger COUNTER = new AtomicInteger();

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;


    @Test
    void listsInitialSeedDoctorsWithoutManualRegistration() throws Exception {
        mockMvc.perform(get("/api/doctors"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.fullName == 'Dra. Maria Gonzalez')]").exists())
                .andExpect(jsonPath("$[?(@.fullName == 'Dr. Carlos Ruiz')]").exists())
                .andExpect(jsonPath("$[?(@.fullName == 'Dra. Ana Lopez')]").exists());
    }
    @Test
    void runsCriticalAppointmentFlowThroughHttpApi() throws Exception {
        String suffix = nextSuffix();
        String doctorId = createDoctor(suffix);
        String patientId = createPatient(suffix, "DOCAPI" + suffix);
        String slot = "2026-06-22T08:00:00";

        mockMvc.perform(get("/api/doctors"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").exists());

        mockMvc.perform(get("/api/doctors/{id}", doctorId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(doctorId));

        mockMvc.perform(get("/api/patients/{id}", patientId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(patientId));

        mockMvc.perform(get("/api/patients/by-document/{document}", "DOCAPI" + suffix))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(patientId));

        mockMvc.perform(get("/api/doctors/{doctorId}/availability", doctorId)
                        .queryParam("startDate", "2026-06-22")
                        .queryParam("endDate", "2026-06-22"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].startDateTime").value(slot));

        String appointmentPayload = appointmentPayload(patientId, doctorId, slot);
        JsonNode createdAppointment = performPostAppointment("flow-key-" + suffix, appointmentPayload, 201);
        String appointmentId = createdAppointment.get("id").asText();

        JsonNode retriedAppointment = performPostAppointment("flow-key-" + suffix, appointmentPayload, 201);
        assertThat(retriedAppointment.get("id").asText()).isEqualTo(appointmentId);

        mockMvc.perform(get("/api/appointments/{id}", appointmentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(appointmentId));

        mockMvc.perform(get("/api/appointments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").exists());

        mockMvc.perform(get("/api/appointments")
                        .queryParam("doctorId", doctorId)
                        .queryParam("patientId", patientId)
                        .queryParam("status", "PROGRAMADA")
                        .queryParam("startDate", "2026-06-22")
                        .queryParam("endDate", "2026-06-22"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(appointmentId));

        mockMvc.perform(patch("/api/appointments/{id}/cancel", appointmentId)
                        .header("Idempotency-Key", "cancel-key-" + suffix))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELADA"));
    }

    @Test
    void reschedulesAppointmentThroughHttpApi() throws Exception {
        String suffix = nextSuffix();
        String doctorId = createDoctor(suffix);
        String patientId = createPatient(suffix, "DOCAPI" + suffix);
        String appointmentId = performPostAppointment("reschedule-create-key-" + suffix,
                appointmentPayload(patientId, doctorId, "2026-06-23T08:00:00"), 201).get("id").asText();

        mockMvc.perform(post("/api/appointments/{id}/reschedule", appointmentId)
                        .header("Idempotency-Key", "reschedule-key-" + suffix)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"newScheduledAt\":\"2026-06-23T09:00:00\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", org.hamcrest.Matchers.startsWith("/api/appointments/")))
                .andExpect(jsonPath("$.status").value("PROGRAMADA"))
                .andExpect(jsonPath("$.scheduledAt").value("2026-06-23T09:00:00"));
    }

    @Test
    void returnsValidationErrorForInvalidDoctorRequest() throws Exception {
        mockMvc.perform(post("/api/doctors")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"A\",\"specialty\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.path").value("/api/doctors"));
    }

    @Test
    void returnsConflictForDuplicatePatientDocument() throws Exception {
        String suffix = nextSuffix();
        String document = "DOCAPI" + suffix;
        createPatient(suffix, document);

        mockMvc.perform(post("/api/patients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patientPayload("Paciente Dos " + suffix, document)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_PATIENT_DOCUMENT"));
    }

    @Test
    void returnsConflictForDoctorSlotAndPatientSlotConflicts() throws Exception {
        String suffix = nextSuffix();
        String doctorId = createDoctor(suffix);
        String otherDoctorId = createDoctor(suffix + "B");
        String patientId = createPatient(suffix, "DOCAPI" + suffix);
        String otherPatientId = createPatient(suffix + "B", "DOCAPI" + suffix + "B");
        String slot = "2026-06-24T08:00:00";
        performPostAppointment("conflict-key-" + suffix, appointmentPayload(patientId, doctorId, slot), 201);

        mockMvc.perform(post("/api/appointments")
                        .header("Idempotency-Key", "doctor-conflict-key-" + suffix)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(appointmentPayload(otherPatientId, doctorId, slot)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DOCTOR_SLOT_CONFLICT"));

        mockMvc.perform(post("/api/appointments")
                        .header("Idempotency-Key", "patient-conflict-key-" + suffix)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(appointmentPayload(patientId, otherDoctorId, slot)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PATIENT_SLOT_CONFLICT"));
    }

    @Test
    void returnsConflictWhenIdempotencyKeyIsReusedWithDifferentPayload() throws Exception {
        String suffix = nextSuffix();
        String doctorId = createDoctor(suffix);
        String patientId = createPatient(suffix, "DOCAPI" + suffix);
        performPostAppointment("idem-conflict-key-" + suffix, appointmentPayload(patientId, doctorId, "2026-06-25T08:00:00"), 201);

        mockMvc.perform(post("/api/appointments")
                        .header("Idempotency-Key", "idem-conflict-key-" + suffix)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(appointmentPayload(patientId, doctorId, "2026-06-25T09:00:00")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("IDEMPOTENCY_PAYLOAD_CONFLICT"));
    }

    @Test
    void returnsBadRequestForMissingHeaderMissingParameterAndMalformedValues() throws Exception {
        String suffix = nextSuffix();
        String doctorId = createDoctor(suffix);
        String patientId = createPatient(suffix, "DOCAPI" + suffix);

        mockMvc.perform(post("/api/appointments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(appointmentPayload(patientId, doctorId, "2026-06-26T08:00:00")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MISSING_REQUIRED_HEADER"));

        mockMvc.perform(get("/api/doctors/{doctorId}/availability", doctorId)
                        .queryParam("startDate", "2026-06-22"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MISSING_REQUIRED_PARAMETER"));

        mockMvc.perform(get("/api/appointments")
                        .queryParam("status", "NO_EXISTE"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    void returnsNotFoundForMissingResources() throws Exception {
        mockMvc.perform(get("/api/doctors/{id}", "missing-doctor"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("DOCTOR_NOT_FOUND"));

        mockMvc.perform(get("/api/patients/{id}", "missing-patient"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PATIENT_NOT_FOUND"));

        mockMvc.perform(get("/api/appointments/{id}", "missing-appointment"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("APPOINTMENT_NOT_FOUND"));
    }

    private JsonNode performPostAppointment(String idempotencyKey, String payload, int expectedStatus) throws Exception {
        String response = mockMvc.perform(post("/api/appointments")
                        .header("Idempotency-Key", idempotencyKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().is(expectedStatus))
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readTree(response);
    }

    private String createDoctor(String suffix) throws Exception {
        String response = mockMvc.perform(post("/api/doctors")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Dra. Api " + suffix + "\",\"specialty\":\"Cardiologia\",\"phone\":\"5550000\",\"email\":\"doctor" + suffix + "@medisalud.com\"}"))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readTree(response).get("id").asText();
    }

    private String createPatient(String suffix, String document) throws Exception {
        String response = mockMvc.perform(post("/api/patients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patientPayload("Paciente Api " + suffix, document)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readTree(response).get("id").asText();
    }

    private static String patientPayload(String name, String document) {
        return "{\"fullName\":\"" + name + "\",\"identityDocument\":\"" + document
                + "\",\"phone\":\"5551000\",\"email\":\"" + document.toLowerCase()
                + "@medisalud.com\",\"birthDate\":\"1990-01-01\"}";
    }

    private static String appointmentPayload(String patientId, String doctorId, String scheduledAt) {
        return "{\"patientId\":\"" + patientId + "\",\"doctorId\":\"" + doctorId
                + "\",\"scheduledAt\":\"" + LocalDateTime.parse(scheduledAt) + "\"}";
    }

    private static String nextSuffix() {
        return String.valueOf(COUNTER.incrementAndGet());
    }
}