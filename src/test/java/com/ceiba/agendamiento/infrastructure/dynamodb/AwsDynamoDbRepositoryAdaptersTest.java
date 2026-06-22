package com.ceiba.agendamiento.infrastructure.dynamodb;

import com.ceiba.agendamiento.domain.exception.DomainErrorCode;
import com.ceiba.agendamiento.domain.exception.DomainException;
import com.ceiba.agendamiento.domain.model.Appointment;
import com.ceiba.agendamiento.domain.model.AppointmentSearchCriteria;
import com.ceiba.agendamiento.domain.model.AppointmentStatus;
import com.ceiba.agendamiento.domain.model.Doctor;
import com.ceiba.agendamiento.domain.model.IdempotencyRecord;
import com.ceiba.agendamiento.domain.model.Patient;
import com.ceiba.agendamiento.domain.model.Penalty;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.PutItemResponse;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;
import software.amazon.awssdk.services.dynamodb.model.ScanRequest;
import software.amazon.awssdk.services.dynamodb.model.ScanResponse;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AwsDynamoDbRepositoryAdaptersTest {

    private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 6, 21, 10, 0);
    private static final LocalDateTime SLOT = LocalDateTime.of(2026, 6, 22, 8, 0);

    @Test
    void doctorRepositorySavesFindsAndScans() {
        DynamoDbClient client = mock(DynamoDbClient.class);
        DynamoDbProperties properties = properties();
        DynamoDbDoctorRepositoryAdapter repository = new DynamoDbDoctorRepositoryAdapter(client, properties);
        Doctor doctor = new Doctor("doc-1", "Dra. Maria Gonzalez", "Cardiologia", null, "maria@medisalud.com");
        when(client.putItem(any(PutItemRequest.class))).thenReturn(PutItemResponse.builder().build());
        when(client.getItem(any(GetItemRequest.class))).thenReturn(GetItemResponse.builder().item(doctorItem()).build());
        when(client.scan(any(ScanRequest.class))).thenReturn(ScanResponse.builder().items(doctorItem()).build());

        assertThat(repository.save(doctor)).isEqualTo(doctor);
        assertThat(repository.findById("doc-1")).contains(doctor);
        assertThat(repository.findAll()).containsExactly(doctor);

        ArgumentCaptor<PutItemRequest> putCaptor = ArgumentCaptor.forClass(PutItemRequest.class);
        verify(client).putItem(putCaptor.capture());
        assertThat(putCaptor.getValue().tableName()).isEqualTo("DoctorsTest");
        assertThat(putCaptor.getValue().item().get("doctorId").s()).isEqualTo("doc-1");
    }

    @Test
    void doctorRepositoryReturnsEmptyWhenItemDoesNotExist() {
        DynamoDbClient client = mock(DynamoDbClient.class);
        when(client.getItem(any(GetItemRequest.class))).thenReturn(GetItemResponse.builder().build());

        assertThat(new DynamoDbDoctorRepositoryAdapter(client, properties()).findById("missing")).isEmpty();
    }

    @Test
    void patientRepositorySavesFindsQueriesAndChecksDocument() {
        DynamoDbClient client = mock(DynamoDbClient.class);
        DynamoDbPatientRepositoryAdapter repository = new DynamoDbPatientRepositoryAdapter(client, properties());
        Patient patient = new Patient("pat-1", "Ana Perez", "1234567", "5551000", "ana@medisalud.com", LocalDate.of(1990, 1, 1));
        when(client.putItem(any(PutItemRequest.class))).thenReturn(PutItemResponse.builder().build());
        when(client.getItem(any(GetItemRequest.class))).thenReturn(GetItemResponse.builder().item(patientItem()).build());
        when(client.query(any(QueryRequest.class))).thenReturn(QueryResponse.builder().items(patientItem()).build());

        assertThat(repository.save(patient)).isEqualTo(patient);
        assertThat(repository.findById("pat-1")).contains(patient);
        assertThat(repository.findByIdentityDocument("1234567")).contains(patient);
        assertThat(repository.existsByIdentityDocument("1234567")).isTrue();

        ArgumentCaptor<QueryRequest> queryCaptor = ArgumentCaptor.forClass(QueryRequest.class);
        verify(client, org.mockito.Mockito.times(2)).query(queryCaptor.capture());
        assertThat(queryCaptor.getAllValues()).allMatch(request -> "IdentityDocumentIndex".equals(request.indexName()));
    }

    @Test
    void patientRepositoryReturnsEmptyForMissingItemAndDocument() {
        DynamoDbClient client = mock(DynamoDbClient.class);
        DynamoDbPatientRepositoryAdapter repository = new DynamoDbPatientRepositoryAdapter(client, properties());
        when(client.getItem(any(GetItemRequest.class))).thenReturn(GetItemResponse.builder().build());
        when(client.query(any(QueryRequest.class))).thenReturn(QueryResponse.builder().items(List.of()).build());

        assertThat(repository.findById("missing")).isEmpty();
        assertThat(repository.findByIdentityDocument("missing")).isEmpty();
        assertThat(repository.existsByIdentityDocument("missing")).isFalse();
    }

    @Test
    void appointmentRepositorySavesFindsAndDetectsConflicts() {
        DynamoDbClient client = mock(DynamoDbClient.class);
        DynamoDbAppointmentRepositoryAdapter repository = new DynamoDbAppointmentRepositoryAdapter(client, properties());
        Appointment appointment = appointment("app-1", AppointmentStatus.PROGRAMADA, null, SLOT);
        when(client.putItem(any(PutItemRequest.class))).thenReturn(PutItemResponse.builder().build());
        when(client.getItem(any(GetItemRequest.class))).thenReturn(GetItemResponse.builder().item(appointmentItem("app-1", "pat-1", "doc-1", "PROGRAMADA", null, SLOT)).build());
        when(client.query(any(QueryRequest.class))).thenReturn(QueryResponse.builder()
                .items(appointmentItem("app-1", "pat-1", "doc-1", "PROGRAMADA", null, SLOT))
                .build());

        assertThat(repository.save(appointment)).isEqualTo(appointment);
        assertThat(repository.findById("app-1")).contains(appointment);
        assertThat(repository.existsScheduledByDoctorAndScheduledAt("doc-1", SLOT)).isTrue();
        assertThat(repository.existsScheduledByPatientAndScheduledAt("pat-1", SLOT)).isTrue();
        assertThat(repository.findScheduledByDoctorAndDateRange("doc-1", SLOT.minusHours(1), SLOT.plusHours(1)))
                .containsExactly(appointment);
    }

    @Test
    void appointmentRepositoryReturnsEmptyAndIgnoresCancelledConflicts() {
        DynamoDbClient client = mock(DynamoDbClient.class);
        DynamoDbAppointmentRepositoryAdapter repository = new DynamoDbAppointmentRepositoryAdapter(client, properties());
        when(client.getItem(any(GetItemRequest.class))).thenReturn(GetItemResponse.builder().build());
        when(client.query(any(QueryRequest.class))).thenReturn(QueryResponse.builder()
                .items(appointmentItem("app-1", "pat-1", "doc-1", "CANCELADA", CREATED_AT, SLOT))
                .build());

        assertThat(repository.findById("missing")).isEmpty();
        assertThat(repository.existsScheduledByDoctorAndScheduledAt("doc-1", SLOT)).isFalse();
        assertThat(repository.existsScheduledByPatientAndScheduledAt("pat-1", SLOT)).isFalse();
        assertThat(repository.findScheduledByDoctorAndDateRange("doc-1", null, null)).isEmpty();
    }

    @Test
    void appointmentRepositoryFiltersByDoctorPatientStatusAndScanFallback() {
        DynamoDbClient client = mock(DynamoDbClient.class);
        DynamoDbAppointmentRepositoryAdapter repository = new DynamoDbAppointmentRepositoryAdapter(client, properties());
        Map<String, AttributeValue> item = appointmentItem("app-1", "pat-1", "doc-1", "PROGRAMADA", null, SLOT);
        when(client.query(any(QueryRequest.class))).thenReturn(QueryResponse.builder().items(item).build());
        when(client.scan(any(ScanRequest.class))).thenReturn(ScanResponse.builder().items(item).build());

        assertThat(repository.findByCriteria(new AppointmentSearchCriteria("doc-1", null, null, SLOT.minusHours(1), SLOT.plusHours(1)))).hasSize(1);
        assertThat(repository.findByCriteria(new AppointmentSearchCriteria(null, "pat-1", null, SLOT, null))).hasSize(1);
        assertThat(repository.findByCriteria(new AppointmentSearchCriteria(null, null, AppointmentStatus.PROGRAMADA, null, SLOT.plusHours(1)))).hasSize(1);
        assertThat(repository.findByCriteria(new AppointmentSearchCriteria(null, null, null, null, null))).hasSize(1);
        assertThat(repository.findByCriteria(new AppointmentSearchCriteria("doc-x", null, null, null, null))).isEmpty();
        assertThat(repository.findByCriteria(new AppointmentSearchCriteria(null, "pat-x", null, null, null))).isEmpty();
        assertThat(repository.findByCriteria(new AppointmentSearchCriteria(null, null, AppointmentStatus.CANCELADA, null, null))).isEmpty();
        assertThat(repository.findByCriteria(new AppointmentSearchCriteria(null, null, null, SLOT.plusMinutes(1), null))).isEmpty();
        assertThat(repository.findByCriteria(new AppointmentSearchCriteria(null, null, null, null, SLOT.minusMinutes(1)))).isEmpty();
    }

    @Test
    void penaltyRepositorySavesAndCountsByPatientIndex() {
        DynamoDbClient client = mock(DynamoDbClient.class);
        DynamoDbPenaltyRepositoryAdapter repository = new DynamoDbPenaltyRepositoryAdapter(client, properties());
        Penalty penalty = new Penalty("pen-1", "pat-1", "app-1", CREATED_AT, "Cancelacion tardia");
        when(client.putItem(any(PutItemRequest.class))).thenReturn(PutItemResponse.builder().build());
        when(client.query(any(QueryRequest.class))).thenReturn(QueryResponse.builder().count(2).build());

        assertThat(repository.save(penalty)).isEqualTo(penalty);
        assertThat(repository.countByPatientIdAndCreatedAtAfter("pat-1", CREATED_AT.minusDays(30))).isEqualTo(2);

        ArgumentCaptor<QueryRequest> queryCaptor = ArgumentCaptor.forClass(QueryRequest.class);
        verify(client).query(queryCaptor.capture());
        assertThat(queryCaptor.getValue().indexName()).isEqualTo("PatientPenaltyIndex");
    }

    @Test
    void idempotencyRepositorySavesFindsAndProtectsStartedRecords() {
        DynamoDbClient client = mock(DynamoDbClient.class);
        DynamoDbIdempotencyRepositoryAdapter repository = new DynamoDbIdempotencyRepositoryAdapter(client, properties());
        IdempotencyRecord started = IdempotencyRecord.started("key-1", "OP", "hash", CREATED_AT, CREATED_AT.plusDays(1));
        IdempotencyRecord completed = started.complete("app-1");
        when(client.putItem(any(PutItemRequest.class))).thenReturn(PutItemResponse.builder().build());
        when(client.getItem(any(GetItemRequest.class))).thenReturn(GetItemResponse.builder().item(idempotencyItem()).build());

        assertThat(repository.save(started)).isEqualTo(started);
        assertThat(repository.save(completed)).isEqualTo(completed);
        assertThat(repository.findByKey("key-1")).contains(completed);

        ArgumentCaptor<PutItemRequest> putCaptor = ArgumentCaptor.forClass(PutItemRequest.class);
        verify(client, org.mockito.Mockito.times(2)).putItem(putCaptor.capture());
        assertThat(putCaptor.getAllValues().get(0).conditionExpression()).isEqualTo("attribute_not_exists(idempotencyKey)");
        assertThat(putCaptor.getAllValues().get(1).conditionExpression()).isNull();
        assertThat(putCaptor.getAllValues().get(1).item().get("expiresAt").n())
                .isEqualTo(Long.toString(CREATED_AT.plusDays(1).toEpochSecond(ZoneOffset.UTC)));
    }

    @Test
    void idempotencyRepositoryReturnsEmptyAndMapsConditionalFailure() {
        DynamoDbClient client = mock(DynamoDbClient.class);
        DynamoDbIdempotencyRepositoryAdapter repository = new DynamoDbIdempotencyRepositoryAdapter(client, properties());
        IdempotencyRecord started = IdempotencyRecord.started("key-1", "OP", "hash", CREATED_AT, CREATED_AT.plusDays(1));
        when(client.getItem(any(GetItemRequest.class))).thenReturn(GetItemResponse.builder().build());
        when(client.putItem(any(PutItemRequest.class))).thenThrow(ConditionalCheckFailedException.builder().message("exists").build());

        assertThat(repository.findByKey("missing")).isEmpty();
        assertThatThrownBy(() -> repository.save(started))
                .isInstanceOfSatisfying(DomainException.class,
                        error -> assertThat(error.code()).isEqualTo(DomainErrorCode.IDEMPOTENCY_IN_PROGRESS));
    }

    @Test
    void repositoriesReturnEmptyWhenDynamoDbReturnsEmptyItems() {
        DynamoDbClient client = mock(DynamoDbClient.class);
        when(client.getItem(any(GetItemRequest.class))).thenReturn(GetItemResponse.builder().item(Map.of()).build());

        assertThat(new DynamoDbDoctorRepositoryAdapter(client, properties()).findById("missing")).isEmpty();
        assertThat(new DynamoDbPatientRepositoryAdapter(client, properties()).findById("missing")).isEmpty();
        assertThat(new DynamoDbAppointmentRepositoryAdapter(client, properties()).findById("missing")).isEmpty();
        assertThat(new DynamoDbIdempotencyRepositoryAdapter(client, properties()).findByKey("missing")).isEmpty();
    }
    private static DynamoDbProperties properties() {
        DynamoDbProperties properties = new DynamoDbProperties();
        properties.setDoctorsTable("DoctorsTest");
        properties.setPatientsTable("PatientsTest");
        properties.setAppointmentsTable("AppointmentsTest");
        properties.setPenaltiesTable("PenaltiesTest");
        properties.setIdempotencyTable("IdempotencyTest");
        return properties;
    }

    private static Appointment appointment(String id, AppointmentStatus status, LocalDateTime cancelledAt, LocalDateTime scheduledAt) {
        return new Appointment(id, "pat-1", "doc-1", scheduledAt, status, cancelledAt, CREATED_AT, CREATED_AT);
    }

    private static Map<String, AttributeValue> doctorItem() {
        return Map.of(
                "doctorId", AttributeValue.fromS("doc-1"),
                "fullName", AttributeValue.fromS("Dra. Maria Gonzalez"),
                "specialty", AttributeValue.fromS("Cardiologia"),
                "phone", AttributeValue.fromNul(true),
                "email", AttributeValue.fromS("maria@medisalud.com")
        );
    }

    private static Map<String, AttributeValue> patientItem() {
        return Map.of(
                "patientId", AttributeValue.fromS("pat-1"),
                "fullName", AttributeValue.fromS("Ana Perez"),
                "identityDocument", AttributeValue.fromS("1234567"),
                "phone", AttributeValue.fromS("5551000"),
                "email", AttributeValue.fromS("ana@medisalud.com"),
                "birthDate", AttributeValue.fromS("1990-01-01")
        );
    }

    private static Map<String, AttributeValue> appointmentItem(String id, String patientId, String doctorId, String status,
                                                               LocalDateTime cancelledAt, LocalDateTime scheduledAt) {
        return Map.of(
                "appointmentId", AttributeValue.fromS(id),
                "patientId", AttributeValue.fromS(patientId),
                "doctorId", AttributeValue.fromS(doctorId),
                "scheduledAt", AttributeValue.fromS(scheduledAt.toString()),
                "status", AttributeValue.fromS(status),
                "cancelledAt", cancelledAt == null ? AttributeValue.fromNul(true) : AttributeValue.fromS(cancelledAt.toString()),
                "createdAt", AttributeValue.fromS(CREATED_AT.toString()),
                "updatedAt", AttributeValue.fromS(CREATED_AT.toString())
        );
    }

    private static Map<String, AttributeValue> idempotencyItem() {
        return Map.of(
                "idempotencyKey", AttributeValue.fromS("key-1"),
                "operation", AttributeValue.fromS("OP"),
                "requestHash", AttributeValue.fromS("hash"),
                "responseReference", AttributeValue.fromS("app-1"),
                "createdAt", AttributeValue.fromS(CREATED_AT.toString()),
                "expiresAtDateTime", AttributeValue.fromS(CREATED_AT.plusDays(1).toString()),
                "expiresAt", AttributeValue.fromN("1782021600")
        );
    }
}
