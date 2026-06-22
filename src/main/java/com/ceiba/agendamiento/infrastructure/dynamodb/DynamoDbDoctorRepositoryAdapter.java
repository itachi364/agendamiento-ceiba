package com.ceiba.agendamiento.infrastructure.dynamodb;

import com.ceiba.agendamiento.domain.model.Doctor;
import com.ceiba.agendamiento.domain.port.DoctorRepositoryPort;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.ScanRequest;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
@ConditionalOnProperty(name = "app.persistence.type", havingValue = "dynamodb")
public class DynamoDbDoctorRepositoryAdapter implements DoctorRepositoryPort {

    private final DynamoDbClient dynamoDbClient;
    private final DynamoDbProperties properties;

    public DynamoDbDoctorRepositoryAdapter(DynamoDbClient dynamoDbClient, DynamoDbProperties properties) {
        this.dynamoDbClient = dynamoDbClient;
        this.properties = properties;
    }

    @Override
    public Doctor save(Doctor doctor) {
        dynamoDbClient.putItem(PutItemRequest.builder()
                .tableName(properties.getDoctorsTable())
                .item(toItem(doctor))
                .build());
        return doctor;
    }

    @Override
    public Optional<Doctor> findById(String id) {
        Map<String, software.amazon.awssdk.services.dynamodb.model.AttributeValue> key = Map.of(
                "doctorId", DynamoDbAttributeMapper.text(id)
        );
        return Optional.of(dynamoDbClient.getItem(GetItemRequest.builder()
                        .tableName(properties.getDoctorsTable())
                        .key(key)
                        .build()))
                .filter(response -> response.hasItem() && !response.item().isEmpty())
                .map(response -> toDoctor(response.item()));
    }

    @Override
    public List<Doctor> findAll() {
        return dynamoDbClient.scan(ScanRequest.builder()
                        .tableName(properties.getDoctorsTable())
                        .build())
                .items()
                .stream()
                .map(this::toDoctor)
                .toList();
    }

    private Map<String, software.amazon.awssdk.services.dynamodb.model.AttributeValue> toItem(Doctor doctor) {
        Map<String, software.amazon.awssdk.services.dynamodb.model.AttributeValue> item = new HashMap<>();
        item.put("doctorId", DynamoDbAttributeMapper.text(doctor.id()));
        item.put("fullName", DynamoDbAttributeMapper.text(doctor.fullName()));
        item.put("specialty", DynamoDbAttributeMapper.text(doctor.specialty()));
        item.put("phone", DynamoDbAttributeMapper.text(doctor.phone()));
        item.put("email", DynamoDbAttributeMapper.text(doctor.email()));
        return item;
    }

    private Doctor toDoctor(Map<String, software.amazon.awssdk.services.dynamodb.model.AttributeValue> item) {
        return new Doctor(
                DynamoDbAttributeMapper.stringValue(item.get("doctorId")),
                DynamoDbAttributeMapper.stringValue(item.get("fullName")),
                DynamoDbAttributeMapper.stringValue(item.get("specialty")),
                DynamoDbAttributeMapper.stringValue(item.get("phone")),
                DynamoDbAttributeMapper.stringValue(item.get("email"))
        );
    }
}