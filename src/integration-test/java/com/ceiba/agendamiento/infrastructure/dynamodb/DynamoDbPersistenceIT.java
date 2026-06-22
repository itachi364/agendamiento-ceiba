package com.ceiba.agendamiento.infrastructure.dynamodb;

import com.ceiba.agendamiento.application.usecase.RegisterPatientCommand;
import com.ceiba.agendamiento.application.usecase.RegisterPatientUseCase;
import com.ceiba.agendamiento.domain.exception.DomainErrorCode;
import com.ceiba.agendamiento.domain.exception.DomainException;
import com.ceiba.agendamiento.domain.model.Appointment;
import com.ceiba.agendamiento.domain.model.AppointmentSearchCriteria;
import com.ceiba.agendamiento.domain.model.AppointmentStatus;
import com.ceiba.agendamiento.domain.model.Doctor;
import com.ceiba.agendamiento.domain.model.IdempotencyRecord;
import com.ceiba.agendamiento.domain.model.Patient;
import com.ceiba.agendamiento.domain.model.Penalty;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.localstack.LocalStackContainer;
import org.testcontainers.utility.DockerImageName;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeDefinition;
import software.amazon.awssdk.services.dynamodb.model.BillingMode;
import software.amazon.awssdk.services.dynamodb.model.CreateTableRequest;
import software.amazon.awssdk.services.dynamodb.model.DescribeTableRequest;
import software.amazon.awssdk.services.dynamodb.model.GlobalSecondaryIndex;
import software.amazon.awssdk.services.dynamodb.model.KeySchemaElement;
import software.amazon.awssdk.services.dynamodb.model.KeyType;
import software.amazon.awssdk.services.dynamodb.model.Projection;
import software.amazon.awssdk.services.dynamodb.model.ProjectionType;
import software.amazon.awssdk.services.dynamodb.model.ScalarAttributeType;
import software.amazon.awssdk.services.dynamodb.model.TimeToLiveSpecification;
import software.amazon.awssdk.services.dynamodb.model.UpdateTimeToLiveRequest;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.testcontainers.containers.localstack.LocalStackContainer.Service.DYNAMODB;

@EnabledIfSystemProperty(named = "runDockerIT", matches = "true")
class DynamoDbPersistenceIT {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 6, 22, 9, 0);
    private static final LocalDateTime SLOT = LocalDateTime.of(2026, 6, 22, 10, 0);

    private static LocalStackContainer localStack;
    private static DynamoDbClient client;
    private static DynamoDbProperties properties;

    @BeforeAll
    static void setUp() {
        Assumptions.assumeTrue(DockerClientFactory.instance().isDockerAvailable(),
                "Docker no esta disponible para LocalStack/Testcontainers.");
        localStack = new LocalStackContainer(DockerImageName.parse("localstack/localstack:3.8.1"))
                .withServices(DYNAMODB);
        localStack.start();
        client = DynamoDbClient.builder()
                .endpointOverride(localStack.getEndpointOverride(DYNAMODB))
                .region(Region.of(localStack.getRegion()))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(localStack.getAccessKey(), localStack.getSecretKey())))
                .build();
        properties = properties();
        createTables();
    }

    @AfterAll
    static void tearDown() {
        if (client != null) {
            client.close();
        }
        if (localStack != null) {
            localStack.stop();
        }
    }

    @Test
    void persistsAndQueriesDynamoDbAccessPatterns() {
        DynamoDbDoctorRepositoryAdapter doctors = new DynamoDbDoctorRepositoryAdapter(client, properties);
        DynamoDbPatientRepositoryAdapter patients = new DynamoDbPatientRepositoryAdapter(client, properties);
        DynamoDbAppointmentRepositoryAdapter appointments = new DynamoDbAppointmentRepositoryAdapter(client, properties);
        DynamoDbPenaltyRepositoryAdapter penalties = new DynamoDbPenaltyRepositoryAdapter(client, properties);
        DynamoDbIdempotencyRepositoryAdapter idempotency = new DynamoDbIdempotencyRepositoryAdapter(client, properties);

        Doctor doctor = new Doctor("doc-1", "Dra. Ana Ruiz", "Cardiologia", "5551000", "ana.ruiz@medisalud.com");
        Patient patient = new Patient("pat-1", "Luis Perez", "1234567", "5552000", "luis.perez@medisalud.com", LocalDate.of(1990, 1, 1));
        Appointment appointment = Appointment.scheduled("app-1", patient.id(), doctor.id(), SLOT, NOW);
        Appointment cancelled = appointment.cancel(NOW.plusHours(1));
        Penalty penalty = new Penalty("pen-1", patient.id(), appointment.id(), NOW.plusHours(1), "Cancelacion tardia");
        IdempotencyRecord started = IdempotencyRecord.started("idem-1", "RESERVE", "hash-1", NOW, NOW.plusDays(1));
        IdempotencyRecord completed = started.complete(appointment.id());

        assertThat(doctors.save(doctor)).isEqualTo(doctor);
        assertThat(patients.save(patient)).isEqualTo(patient);
        assertThat(appointments.save(appointment)).isEqualTo(appointment);
        assertThat(penalties.save(penalty)).isEqualTo(penalty);
        assertThat(idempotency.save(started)).isEqualTo(started);
        assertThat(idempotency.save(completed)).isEqualTo(completed);

        assertThat(doctors.findById(doctor.id())).contains(doctor);
        assertThat(doctors.findAll()).contains(doctor);
        assertThat(patients.findById(patient.id())).contains(patient);
        eventually(() -> assertThat(patients.findByIdentityDocument(patient.identityDocument())).contains(patient));
        eventually(() -> assertThat(patients.existsByIdentityDocument(patient.identityDocument())).isTrue());
        assertThat(appointments.findById(appointment.id())).contains(appointment);
        assertThat(idempotency.findByKey(started.key())).contains(completed);

        eventually(() -> assertThat(appointments.existsScheduledByDoctorAndScheduledAt(doctor.id(), SLOT)).isTrue());
        eventually(() -> assertThat(appointments.existsScheduledByPatientAndScheduledAt(patient.id(), SLOT)).isTrue());
        eventually(() -> assertThat(appointments.findScheduledByDoctorAndDateRange(doctor.id(), SLOT.minusHours(1), SLOT.plusHours(1)))
                .containsExactly(appointment));
        eventually(() -> assertThat(appointments.findByCriteria(new AppointmentSearchCriteria(null, patient.id(), null, SLOT.minusHours(1), SLOT.plusHours(1))))
                .containsExactly(appointment));

        assertThat(appointments.save(cancelled)).isEqualTo(cancelled);
        assertThat(appointments.findById(appointment.id())).contains(cancelled);
        eventually(() -> assertThat(appointments.existsScheduledByDoctorAndScheduledAt(doctor.id(), SLOT)).isFalse());
        eventually(() -> assertThat(appointments.existsScheduledByPatientAndScheduledAt(patient.id(), SLOT)).isFalse());
        eventually(() -> assertThat(appointments.findScheduledByDoctorAndDateRange(doctor.id(), SLOT.minusHours(1), SLOT.plusHours(1)))
                .isEmpty());
        eventually(() -> assertThat(appointments.findByCriteria(new AppointmentSearchCriteria(null, patient.id(), null, SLOT.minusHours(1), SLOT.plusHours(1))))
                .containsExactly(cancelled));
        eventually(() -> assertThat(appointments.findByCriteria(new AppointmentSearchCriteria(null, null, AppointmentStatus.CANCELADA, SLOT.minusHours(1), SLOT.plusHours(2))))
                .containsExactly(cancelled));
        eventually(() -> assertThat(penalties.countByPatientIdAndCreatedAtAfter(patient.id(), NOW.minusDays(30))).isEqualTo(1));

        assertThatThrownBy(() -> idempotency.save(started))
                .isInstanceOfSatisfying(DomainException.class, exception ->
                        assertThat(exception.code()).isEqualTo(DomainErrorCode.IDEMPOTENCY_IN_PROGRESS));
    }

    @Test
    void patientUseCaseRejectsDuplicateDocumentWithDynamoDbRepository() {
        DynamoDbPatientRepositoryAdapter patients = new DynamoDbPatientRepositoryAdapter(client, properties);
        Clock clock = Clock.fixed(Instant.parse("2026-06-22T09:00:00Z"), ZoneOffset.UTC);
        RegisterPatientUseCase firstRegistration = new RegisterPatientUseCase(patients, () -> "pat-duplicate-1", clock);
        RegisterPatientUseCase duplicatedRegistration = new RegisterPatientUseCase(patients, () -> "pat-duplicate-2", clock);
        RegisterPatientCommand command = new RegisterPatientCommand(
                "Maria Gomez", "7654321", "5553000", "maria.gomez@medisalud.com", LocalDate.of(1992, 5, 20));

        assertThat(firstRegistration.execute(command).id()).isEqualTo("pat-duplicate-1");
        eventually(() -> assertThat(patients.existsByIdentityDocument("7654321")).isTrue());

        assertThatThrownBy(() -> duplicatedRegistration.execute(command))
                .isInstanceOfSatisfying(DomainException.class, exception ->
                        assertThat(exception.code()).isEqualTo(DomainErrorCode.DUPLICATE_PATIENT_DOCUMENT));
    }

    private static DynamoDbProperties properties() {
        DynamoDbProperties dynamoDbProperties = new DynamoDbProperties();
        dynamoDbProperties.setDoctorsTable("DoctorsIT");
        dynamoDbProperties.setPatientsTable("PatientsIT");
        dynamoDbProperties.setAppointmentsTable("AppointmentsIT");
        dynamoDbProperties.setPenaltiesTable("PenaltiesIT");
        dynamoDbProperties.setIdempotencyTable("IdempotencyRecordsIT");
        return dynamoDbProperties;
    }

    private static void createTables() {
        createTable(properties.getDoctorsTable(), "doctorId", null, List.of());
        createTable(properties.getPatientsTable(), "patientId", null, List.of(
                gsi("IdentityDocumentIndex", "identityDocument", null)));
        createTable(properties.getAppointmentsTable(), "appointmentId", null, List.of(
                gsi("DoctorScheduleIndex", "doctorId", "scheduledAt"),
                gsi("PatientScheduleIndex", "patientId", "scheduledAt"),
                gsi("StatusScheduleIndex", "status", "scheduledAt")));
        createTable(properties.getPenaltiesTable(), "penaltyId", null, List.of(
                gsi("PatientPenaltyIndex", "patientId", "createdAt")));
        createTable(properties.getIdempotencyTable(), "idempotencyKey", null, List.of());
        client.updateTimeToLive(UpdateTimeToLiveRequest.builder()
                .tableName(properties.getIdempotencyTable())
                .timeToLiveSpecification(TimeToLiveSpecification.builder()
                        .attributeName("expiresAt")
                        .enabled(true)
                        .build())
                .build());
    }

    private static void createTable(String tableName, String partitionKey, String sortKey, List<GlobalSecondaryIndex> indexes) {
        Map<String, ScalarAttributeType> attributes = new LinkedHashMap<>();
        attributes.put(partitionKey, ScalarAttributeType.S);
        if (sortKey != null) {
            attributes.put(sortKey, ScalarAttributeType.S);
        }
        for (GlobalSecondaryIndex index : indexes) {
            for (KeySchemaElement key : index.keySchema()) {
                attributes.put(key.attributeName(), ScalarAttributeType.S);
            }
        }
        CreateTableRequest.Builder builder = CreateTableRequest.builder()
                .tableName(tableName)
                .billingMode(BillingMode.PAY_PER_REQUEST)
                .keySchema(keySchema(partitionKey, sortKey))
                .attributeDefinitions(attributeDefinitions(attributes));
        if (!indexes.isEmpty()) {
            builder.globalSecondaryIndexes(indexes);
        }
        client.createTable(builder.build());
        client.waiter().waitUntilTableExists(DescribeTableRequest.builder().tableName(tableName).build());
    }

    private static GlobalSecondaryIndex gsi(String indexName, String partitionKey, String sortKey) {
        return GlobalSecondaryIndex.builder()
                .indexName(indexName)
                .keySchema(keySchema(partitionKey, sortKey))
                .projection(Projection.builder().projectionType(ProjectionType.ALL).build())
                .build();
    }

    private static List<KeySchemaElement> keySchema(String partitionKey, String sortKey) {
        List<KeySchemaElement> keys = new ArrayList<>();
        keys.add(KeySchemaElement.builder().attributeName(partitionKey).keyType(KeyType.HASH).build());
        if (sortKey != null) {
            keys.add(KeySchemaElement.builder().attributeName(sortKey).keyType(KeyType.RANGE).build());
        }
        return keys;
    }

    private static List<AttributeDefinition> attributeDefinitions(Map<String, ScalarAttributeType> attributes) {
        return attributes.entrySet().stream()
                .map(entry -> AttributeDefinition.builder()
                        .attributeName(entry.getKey())
                        .attributeType(entry.getValue())
                        .build())
                .toList();
    }

    private static void eventually(Runnable assertion) {
        AssertionError lastError = null;
        for (int attempt = 0; attempt < 20; attempt++) {
            try {
                assertion.run();
                return;
            } catch (AssertionError error) {
                lastError = error;
                sleep();
            }
        }
        throw lastError;
    }

    private static void sleep() {
        try {
            Thread.sleep(100);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("La espera de consistencia eventual fue interrumpida.", exception);
        }
    }
}