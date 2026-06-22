package com.ceiba.agendamiento.infrastructure.dynamodb;

import com.ceiba.agendamiento.domain.model.Appointment;
import com.ceiba.agendamiento.domain.model.AppointmentSearchCriteria;
import com.ceiba.agendamiento.domain.model.AppointmentStatus;
import com.ceiba.agendamiento.domain.port.AppointmentRepositoryPort;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.ScanRequest;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
@ConditionalOnProperty(name = "app.persistence.type", havingValue = "dynamodb")
public class DynamoDbAppointmentRepositoryAdapter implements AppointmentRepositoryPort {

    private static final String DOCTOR_INDEX = "DoctorScheduleIndex";
    private static final String PATIENT_INDEX = "PatientScheduleIndex";
    private static final String STATUS_INDEX = "StatusScheduleIndex";

    private final DynamoDbClient dynamoDbClient;
    private final DynamoDbProperties properties;

    public DynamoDbAppointmentRepositoryAdapter(DynamoDbClient dynamoDbClient, DynamoDbProperties properties) {
        this.dynamoDbClient = dynamoDbClient;
        this.properties = properties;
    }

    @Override
    public Appointment save(Appointment appointment) {
        dynamoDbClient.putItem(PutItemRequest.builder()
                .tableName(properties.getAppointmentsTable())
                .item(toItem(appointment))
                .build());
        return appointment;
    }

    @Override
    public Optional<Appointment> findById(String id) {
        return Optional.of(dynamoDbClient.getItem(GetItemRequest.builder()
                        .tableName(properties.getAppointmentsTable())
                        .key(Map.of("appointmentId", DynamoDbAttributeMapper.text(id)))
                        .build()))
                .filter(response -> response.hasItem() && !response.item().isEmpty())
                .map(response -> toAppointment(response.item()));
    }

    @Override
    public boolean existsScheduledByDoctorAndScheduledAt(String doctorId, LocalDateTime scheduledAt) {
        return queryByExactSlot(DOCTOR_INDEX, "doctorId", doctorId, scheduledAt).stream()
                .anyMatch(this::isScheduled);
    }

    @Override
    public boolean existsScheduledByPatientAndScheduledAt(String patientId, LocalDateTime scheduledAt) {
        return queryByExactSlot(PATIENT_INDEX, "patientId", patientId, scheduledAt).stream()
                .anyMatch(this::isScheduled);
    }

    @Override
    public List<Appointment> findScheduledByDoctorAndDateRange(String doctorId, LocalDateTime start, LocalDateTime end) {
        return queryByPartitionAndRange(DOCTOR_INDEX, "doctorId", doctorId, start, end).stream()
                .filter(this::isScheduled)
                .toList();
    }

    @Override
    public List<Appointment> findByCriteria(AppointmentSearchCriteria criteria) {
        List<Appointment> candidates = queryCandidates(criteria);
        return candidates.stream()
                .filter(appointment -> matchesCriteria(appointment, criteria))
                .toList();
    }

    private List<Appointment> queryCandidates(AppointmentSearchCriteria criteria) {
        if (criteria.doctorId() != null) {
            return queryByPartitionAndRange(DOCTOR_INDEX, "doctorId", criteria.doctorId(), criteria.startDateTime(), criteria.endDateTime());
        }
        if (criteria.patientId() != null) {
            return queryByPartitionAndRange(PATIENT_INDEX, "patientId", criteria.patientId(), criteria.startDateTime(), criteria.endDateTime());
        }
        if (criteria.status() != null) {
            return queryByPartitionAndRange(STATUS_INDEX, "#status", criteria.status().name(), criteria.startDateTime(), criteria.endDateTime());
        }
        return scanAll();
    }

    private List<Appointment> queryByExactSlot(String indexName, String partitionAttribute, String partitionValue,
                                               LocalDateTime scheduledAt) {
        return query(QueryRequest.builder()
                .tableName(properties.getAppointmentsTable())
                .indexName(indexName)
                .keyConditionExpression(partitionAttribute + " = :partitionValue AND scheduledAt = :scheduledAt")
                .expressionAttributeValues(Map.of(
                        ":partitionValue", DynamoDbAttributeMapper.text(partitionValue),
                        ":scheduledAt", DynamoDbAttributeMapper.dateTime(scheduledAt)
                ))
                .build());
    }

    private List<Appointment> queryByPartitionAndRange(String indexName, String partitionAttribute, String partitionValue,
                                                       LocalDateTime start, LocalDateTime end) {
        Map<String, AttributeValue> values = new HashMap<>();
        values.put(":partitionValue", DynamoDbAttributeMapper.text(partitionValue));
        String rangeExpression = rangeExpression(start, end, values);
        QueryRequest.Builder builder = QueryRequest.builder()
                .tableName(properties.getAppointmentsTable())
                .indexName(indexName)
                .keyConditionExpression(partitionAttribute + " = :partitionValue" + rangeExpression)
                .expressionAttributeValues(values);
        if ("#status".equals(partitionAttribute)) {
            builder.expressionAttributeNames(Map.of("#status", "status"));
        }
        return query(builder.build());
    }

    private String rangeExpression(LocalDateTime start, LocalDateTime end, Map<String, AttributeValue> values) {
        if (start != null && end != null) {
            values.put(":start", DynamoDbAttributeMapper.dateTime(start));
            values.put(":end", DynamoDbAttributeMapper.dateTime(end));
            return " AND scheduledAt BETWEEN :start AND :end";
        }
        if (start != null) {
            values.put(":start", DynamoDbAttributeMapper.dateTime(start));
            return " AND scheduledAt >= :start";
        }
        if (end != null) {
            values.put(":end", DynamoDbAttributeMapper.dateTime(end));
            return " AND scheduledAt <= :end";
        }
        return "";
    }

    private List<Appointment> query(QueryRequest request) {
        return dynamoDbClient.query(request).items().stream()
                .map(this::toAppointment)
                .toList();
    }

    private List<Appointment> scanAll() {
        return dynamoDbClient.scan(ScanRequest.builder()
                        .tableName(properties.getAppointmentsTable())
                        .build())
                .items()
                .stream()
                .map(this::toAppointment)
                .toList();
    }

    private boolean matchesCriteria(Appointment appointment, AppointmentSearchCriteria criteria) {
        return matchesText(criteria.doctorId(), appointment.doctorId())
                && matchesText(criteria.patientId(), appointment.patientId())
                && matchesStatus(criteria.status(), appointment.status())
                && isInsideRange(appointment.scheduledAt(), criteria.startDateTime(), criteria.endDateTime());
    }

    private boolean matchesText(String expected, String actual) {
        return expected == null || actual.equals(expected);
    }

    private boolean matchesStatus(AppointmentStatus expected, AppointmentStatus actual) {
        return expected == null || actual == expected;
    }

    private boolean isInsideRange(LocalDateTime scheduledAt, LocalDateTime start, LocalDateTime end) {
        return (start == null || !scheduledAt.isBefore(start)) && (end == null || !scheduledAt.isAfter(end));
    }

    private boolean isScheduled(Appointment appointment) {
        return appointment.status() == AppointmentStatus.PROGRAMADA;
    }

    private Map<String, AttributeValue> toItem(Appointment appointment) {
        Map<String, AttributeValue> item = new HashMap<>();
        item.put("appointmentId", DynamoDbAttributeMapper.text(appointment.id()));
        item.put("patientId", DynamoDbAttributeMapper.text(appointment.patientId()));
        item.put("doctorId", DynamoDbAttributeMapper.text(appointment.doctorId()));
        item.put("scheduledAt", DynamoDbAttributeMapper.dateTime(appointment.scheduledAt()));
        item.put("status", DynamoDbAttributeMapper.text(appointment.status().name()));
        item.put("cancelledAt", DynamoDbAttributeMapper.dateTime(appointment.cancelledAt()));
        item.put("createdAt", DynamoDbAttributeMapper.dateTime(appointment.createdAt()));
        item.put("updatedAt", DynamoDbAttributeMapper.dateTime(appointment.updatedAt()));
        return item;
    }

    private Appointment toAppointment(Map<String, AttributeValue> item) {
        return new Appointment(
                DynamoDbAttributeMapper.stringValue(item.get("appointmentId")),
                DynamoDbAttributeMapper.stringValue(item.get("patientId")),
                DynamoDbAttributeMapper.stringValue(item.get("doctorId")),
                DynamoDbAttributeMapper.localDateTimeValue(item.get("scheduledAt")),
                AppointmentStatus.valueOf(DynamoDbAttributeMapper.stringValue(item.get("status"))),
                DynamoDbAttributeMapper.localDateTimeValue(item.get("cancelledAt")),
                DynamoDbAttributeMapper.localDateTimeValue(item.get("createdAt")),
                DynamoDbAttributeMapper.localDateTimeValue(item.get("updatedAt"))
        );
    }
}