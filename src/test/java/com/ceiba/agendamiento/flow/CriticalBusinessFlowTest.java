package com.ceiba.agendamiento.flow;

import com.ceiba.agendamiento.AgendamientoApplication;
import com.ceiba.agendamiento.domain.model.AppointmentSearchCriteria;
import com.ceiba.agendamiento.domain.model.AppointmentStatus;
import com.ceiba.agendamiento.domain.port.AppointmentRepositoryPort;
import com.ceiba.agendamiento.domain.port.PenaltyRepositoryPort;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = {AgendamientoApplication.class, CriticalBusinessFlowTest.FixedClockConfiguration.class})
@AutoConfigureMockMvc
class CriticalBusinessFlowTest {

    private static final AtomicInteger COUNTER = new AtomicInteger();
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 6, 22, 7, 30);
    private static final LocalDateTime START_OF_DAY = LocalDateTime.of(2026, 6, 22, 0, 0);
    private static final LocalDateTime END_OF_DAY = LocalDateTime.of(2026, 6, 22, 23, 59, 59);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AppointmentRepositoryPort appointmentRepository;

    @Autowired
    private PenaltyRepositoryPort penaltyRepository;

    @Test
    void registersPatientChecksAvailabilityCreatesAppointmentAndListsIt() throws Exception {
        String suffix = nextSuffix();
        String doctorId = createDoctor(suffix);
        String patientId = createPatient(suffix);
        String slot = "2026-06-22T10:00:00";

        mockMvc.perform(get("/api/doctors/{doctorId}/availability", doctorId)
                        .queryParam("startDate", "2026-06-22")
                        .queryParam("endDate", "2026-06-22"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.startDateTime == '2026-06-22T10:00:00')]").exists());

        String appointmentId = createAppointment("flow-create-" + suffix, patientId, doctorId, slot).get("id").asText();

        mockMvc.perform(get("/api/appointments")
                        .queryParam("doctorId", doctorId)
                        .queryParam("patientId", patientId)
                        .queryParam("status", "PROGRAMADA")
                        .queryParam("startDate", "2026-06-22")
                        .queryParam("endDate", "2026-06-22"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(appointmentId));
    }

    @Test
    void lateCancellationCreatesPenalty() throws Exception {
        String suffix = nextSuffix();
        String doctorId = createDoctor(suffix);
        String patientId = createPatient(suffix);
        String appointmentId = createAppointment("late-cancel-create-" + suffix, patientId, doctorId, "2026-06-22T08:00:00")
                .get("id").asText();

        mockMvc.perform(patch("/api/appointments/{id}/cancel", appointmentId)
                        .header("Idempotency-Key", "late-cancel-" + suffix))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELADA"));

        assertThat(penaltyRepository.countByPatientIdAndCreatedAtAfter(patientId, NOW.minusDays(30))).isEqualTo(1);
    }

    @Test
    void threeActivePenaltiesBlockNewAppointment() throws Exception {
        String suffix = nextSuffix();
        String doctorId = createDoctor(suffix);
        String patientId = createPatient(suffix);
        createAndCancelLate("block-1-" + suffix, patientId, doctorId, "2026-06-22T08:00:00");
        createAndCancelLate("block-2-" + suffix, patientId, doctorId, "2026-06-22T08:30:00");
        createAndCancelLate("block-3-" + suffix, patientId, doctorId, "2026-06-22T09:00:00");

        assertThat(penaltyRepository.countByPatientIdAndCreatedAtAfter(patientId, NOW.minusDays(30))).isEqualTo(3);

        mockMvc.perform(post("/api/appointments")
                        .header("Idempotency-Key", "blocked-create-" + suffix)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(appointmentPayload(patientId, doctorId, "2026-06-22T09:30:00")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PATIENT_BLOCKED_BY_PENALTIES"));
    }

    @Test
    void rescheduleCancelsPreviousAppointmentAndCreatesReplacement() throws Exception {
        String suffix = nextSuffix();
        String doctorId = createDoctor(suffix);
        String patientId = createPatient(suffix);
        String previousId = createAppointment("reschedule-create-" + suffix, patientId, doctorId, "2026-06-22T10:30:00")
                .get("id").asText();

        JsonNode replacement = reschedule("reschedule-" + suffix, previousId, "2026-06-22T11:00:00");

        mockMvc.perform(get("/api/appointments/{id}", previousId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELADA"));
        assertThat(replacement.get("status").asText()).isEqualTo("PROGRAMADA");
        assertThat(replacement.get("scheduledAt").asText()).isEqualTo("2026-06-22T11:00:00");
        assertThat(appointmentsForPatient(patientId)).hasSize(2);
    }

    @Test
    void idempotentRetriesDoNotDuplicateCriticalEffects() throws Exception {
        String suffix = nextSuffix();
        String doctorId = createDoctor(suffix);
        String patientId = createPatient(suffix);
        String payload = appointmentPayload(patientId, doctorId, "2026-06-22T08:00:00");

        JsonNode firstReserve = postAppointment("retry-reserve-" + suffix, payload, 201);
        JsonNode retriedReserve = postAppointment("retry-reserve-" + suffix, payload, 201);
        assertThat(retriedReserve.get("id").asText()).isEqualTo(firstReserve.get("id").asText());
        assertThat(appointmentsForPatient(patientId)).hasSize(1);

        String appointmentId = firstReserve.get("id").asText();
        cancel("retry-cancel-" + suffix, appointmentId);
        cancel("retry-cancel-" + suffix, appointmentId);
        assertThat(penaltyRepository.countByPatientIdAndCreatedAtAfter(patientId, NOW.minusDays(30))).isEqualTo(1);

        String reschedulePatientId = createPatient(suffix + "R");
        String rescheduleSourceId = createAppointment("retry-reschedule-create-" + suffix,
                reschedulePatientId, doctorId, "2026-06-22T10:00:00").get("id").asText();
        JsonNode firstReschedule = reschedule("retry-reschedule-" + suffix, rescheduleSourceId, "2026-06-22T11:30:00");
        JsonNode retriedReschedule = reschedule("retry-reschedule-" + suffix, rescheduleSourceId, "2026-06-22T11:30:00");

        assertThat(retriedReschedule.get("id").asText()).isEqualTo(firstReschedule.get("id").asText());
        assertThat(appointmentsForPatient(reschedulePatientId)).hasSize(2);
    }

    private void createAndCancelLate(String keyPrefix, String patientId, String doctorId, String slot) throws Exception {
        String appointmentId = createAppointment(keyPrefix + "-create", patientId, doctorId, slot).get("id").asText();
        cancel(keyPrefix + "-cancel", appointmentId);
    }

    private JsonNode createAppointment(String key, String patientId, String doctorId, String slot) throws Exception {
        return postAppointment(key, appointmentPayload(patientId, doctorId, slot), 201);
    }

    private JsonNode postAppointment(String key, String payload, int expectedStatus) throws Exception {
        String response = mockMvc.perform(post("/api/appointments")
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().is(expectedStatus))
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readTree(response);
    }

    private JsonNode reschedule(String key, String appointmentId, String newSlot) throws Exception {
        String response = mockMvc.perform(post("/api/appointments/{id}/reschedule", appointmentId)
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"newScheduledAt\":\"" + newSlot + "\"}"))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readTree(response);
    }

    private void cancel(String key, String appointmentId) throws Exception {
        mockMvc.perform(patch("/api/appointments/{id}/cancel", appointmentId)
                        .header("Idempotency-Key", key))
                .andExpect(status().isOk());
    }

    private java.util.List<?> appointmentsForPatient(String patientId) {
        return appointmentRepository.findByCriteria(new AppointmentSearchCriteria(null, patientId, null, START_OF_DAY, END_OF_DAY));
    }

    private String createDoctor(String suffix) throws Exception {
        String response = mockMvc.perform(post("/api/doctors")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Dra. Flujo " + suffix
                                + "\",\"specialty\":\"Medicina general\",\"phone\":\"5550000\",\"email\":\"doctor.flow."
                                + suffix.toLowerCase() + "@medisalud.com\"}"))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readTree(response).get("id").asText();
    }

    private String createPatient(String suffix) throws Exception {
        String document = "FLOWDOC" + suffix;
        String response = mockMvc.perform(post("/api/patients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Paciente Flujo " + suffix
                                + "\",\"identityDocument\":\"" + document
                                + "\",\"phone\":\"5551000\",\"email\":\"" + document.toLowerCase()
                                + "@medisalud.com\",\"birthDate\":\"1990-01-01\"}"))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readTree(response).get("id").asText();
    }

    private static String appointmentPayload(String patientId, String doctorId, String scheduledAt) {
        return "{\"patientId\":\"" + patientId + "\",\"doctorId\":\"" + doctorId
                + "\",\"scheduledAt\":\"" + LocalDateTime.parse(scheduledAt) + "\"}";
    }

    private static String nextSuffix() {
        return String.valueOf(COUNTER.incrementAndGet());
    }

    @TestConfiguration
    static class FixedClockConfiguration {
        @Bean
        @Primary
        Clock fixedClock() {
            return Clock.fixed(Instant.parse("2026-06-22T07:30:00Z"), ZoneOffset.UTC);
        }
    }
}