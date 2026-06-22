package com.ceiba.agendamiento.infrastructure.dynamodb;

import com.ceiba.agendamiento.domain.model.Patient;
import com.ceiba.agendamiento.domain.port.PatientRepositoryPort;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Repository
@ConditionalOnProperty(name = "app.persistence.type", havingValue = "dynamodb")
public class DynamoDbPatientRepositoryAdapter implements PatientRepositoryPort {

    private static final String DOCUMENT_INDEX = "IdentityDocumentIndex";

    private final DynamoDbClient dynamoDbClient;
    private final DynamoDbProperties properties;

    public DynamoDbPatientRepositoryAdapter(DynamoDbClient dynamoDbClient, DynamoDbProperties properties) {
        this.dynamoDbClient = dynamoDbClient;
        this.properties = properties;
    }

    @Override
    public Patient save(Patient patient) {
        dynamoDbClient.putItem(PutItemRequest.builder()
                .tableName(properties.getPatientsTable())
                .item(toItem(patient))
                .build());
        return patient;
    }

    @Override
    public Optional<Patient> findById(String id) {
        return Optional.of(dynamoDbClient.getItem(GetItemRequest.builder()
                        .tableName(properties.getPatientsTable())
                        .key(Map.of("patientId", DynamoDbAttributeMapper.text(id)))
                        .build()))
                .filter(response -> response.hasItem() && !response.item().isEmpty())
                .map(response -> toPatient(response.item()));
    }

    @Override
    public Optional<Patient> findByIdentityDocument(String identityDocument) {
        return dynamoDbClient.query(QueryRequest.builder()
                        .tableName(properties.getPatientsTable())
                        .indexName(DOCUMENT_INDEX)
                        .keyConditionExpression("identityDocument = :identityDocument")
                        .expressionAttributeValues(Map.of(":identityDocument", DynamoDbAttributeMapper.text(identityDocument)))
                        .limit(1)
                        .build())
                .items()
                .stream()
                .findFirst()
                .map(this::toPatient);
    }

    @Override
    public boolean existsByIdentityDocument(String identityDocument) {
        return findByIdentityDocument(identityDocument).isPresent();
    }

    private Map<String, software.amazon.awssdk.services.dynamodb.model.AttributeValue> toItem(Patient patient) {
        Map<String, software.amazon.awssdk.services.dynamodb.model.AttributeValue> item = new HashMap<>();
        item.put("patientId", DynamoDbAttributeMapper.text(patient.id()));
        item.put("fullName", DynamoDbAttributeMapper.text(patient.fullName()));
        item.put("identityDocument", DynamoDbAttributeMapper.text(patient.identityDocument()));
        item.put("phone", DynamoDbAttributeMapper.text(patient.phone()));
        item.put("email", DynamoDbAttributeMapper.text(patient.email()));
        item.put("birthDate", DynamoDbAttributeMapper.date(patient.birthDate()));
        return item;
    }

    private Patient toPatient(Map<String, software.amazon.awssdk.services.dynamodb.model.AttributeValue> item) {
        return new Patient(
                DynamoDbAttributeMapper.stringValue(item.get("patientId")),
                DynamoDbAttributeMapper.stringValue(item.get("fullName")),
                DynamoDbAttributeMapper.stringValue(item.get("identityDocument")),
                DynamoDbAttributeMapper.stringValue(item.get("phone")),
                DynamoDbAttributeMapper.stringValue(item.get("email")),
                DynamoDbAttributeMapper.localDateValue(item.get("birthDate"))
        );
    }
}