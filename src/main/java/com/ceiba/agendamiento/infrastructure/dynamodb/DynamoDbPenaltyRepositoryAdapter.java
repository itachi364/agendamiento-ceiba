package com.ceiba.agendamiento.infrastructure.dynamodb;

import com.ceiba.agendamiento.domain.model.Penalty;
import com.ceiba.agendamiento.domain.port.PenaltyRepositoryPort;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Repository
@ConditionalOnProperty(name = "app.persistence.type", havingValue = "dynamodb")
public class DynamoDbPenaltyRepositoryAdapter implements PenaltyRepositoryPort {

    private static final String PATIENT_PENALTY_INDEX = "PatientPenaltyIndex";

    private final DynamoDbClient dynamoDbClient;
    private final DynamoDbProperties properties;

    public DynamoDbPenaltyRepositoryAdapter(DynamoDbClient dynamoDbClient, DynamoDbProperties properties) {
        this.dynamoDbClient = dynamoDbClient;
        this.properties = properties;
    }

    @Override
    public Penalty save(Penalty penalty) {
        dynamoDbClient.putItem(PutItemRequest.builder()
                .tableName(properties.getPenaltiesTable())
                .item(toItem(penalty))
                .build());
        return penalty;
    }

    @Override
    public long countByPatientIdAndCreatedAtAfter(String patientId, LocalDateTime fromInclusive) {
        return dynamoDbClient.query(QueryRequest.builder()
                        .tableName(properties.getPenaltiesTable())
                        .indexName(PATIENT_PENALTY_INDEX)
                        .keyConditionExpression("patientId = :patientId AND createdAt >= :from")
                        .expressionAttributeValues(Map.of(
                                ":patientId", DynamoDbAttributeMapper.text(patientId),
                                ":from", DynamoDbAttributeMapper.dateTime(fromInclusive)
                        ))
                        .select("COUNT")
                        .build())
                .count();
    }

    private Map<String, AttributeValue> toItem(Penalty penalty) {
        Map<String, AttributeValue> item = new HashMap<>();
        item.put("penaltyId", DynamoDbAttributeMapper.text(penalty.id()));
        item.put("patientId", DynamoDbAttributeMapper.text(penalty.patientId()));
        item.put("appointmentId", DynamoDbAttributeMapper.text(penalty.appointmentId()));
        item.put("createdAt", DynamoDbAttributeMapper.dateTime(penalty.createdAt()));
        item.put("reason", DynamoDbAttributeMapper.text(penalty.reason()));
        return item;
    }
}