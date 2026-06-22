package com.ceiba.agendamiento.infrastructure.dynamodb;

import com.ceiba.agendamiento.domain.exception.DomainErrorCode;
import com.ceiba.agendamiento.domain.exception.DomainException;
import com.ceiba.agendamiento.domain.model.IdempotencyRecord;
import com.ceiba.agendamiento.domain.port.IdempotencyRepositoryPort;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;

import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Repository
@ConditionalOnProperty(name = "app.persistence.type", havingValue = "dynamodb")
public class DynamoDbIdempotencyRepositoryAdapter implements IdempotencyRepositoryPort {

    private final DynamoDbClient dynamoDbClient;
    private final DynamoDbProperties properties;

    public DynamoDbIdempotencyRepositoryAdapter(DynamoDbClient dynamoDbClient, DynamoDbProperties properties) {
        this.dynamoDbClient = dynamoDbClient;
        this.properties = properties;
    }

    @Override
    public Optional<IdempotencyRecord> findByKey(String key) {
        return Optional.of(dynamoDbClient.getItem(GetItemRequest.builder()
                        .tableName(properties.getIdempotencyTable())
                        .key(Map.of("idempotencyKey", DynamoDbAttributeMapper.text(key)))
                        .build()))
                .filter(response -> response.hasItem() && !response.item().isEmpty())
                .map(response -> toRecord(response.item()));
    }

    @Override
    public IdempotencyRecord save(IdempotencyRecord record) {
        PutItemRequest.Builder builder = PutItemRequest.builder()
                .tableName(properties.getIdempotencyTable())
                .item(toItem(record));
        if (!record.isCompleted()) {
            builder.conditionExpression("attribute_not_exists(idempotencyKey)");
        }
        try {
            dynamoDbClient.putItem(builder.build());
            return record;
        } catch (ConditionalCheckFailedException exception) {
            throw new DomainException(DomainErrorCode.IDEMPOTENCY_IN_PROGRESS,
                    "La solicitud idempotente esta en proceso.");
        }
    }

    private Map<String, AttributeValue> toItem(IdempotencyRecord record) {
        Map<String, AttributeValue> item = new HashMap<>();
        item.put("idempotencyKey", DynamoDbAttributeMapper.text(record.key()));
        item.put("operation", DynamoDbAttributeMapper.text(record.operation()));
        item.put("requestHash", DynamoDbAttributeMapper.text(record.requestHash()));
        item.put("responseReference", DynamoDbAttributeMapper.text(record.responseReference()));
        item.put("createdAt", DynamoDbAttributeMapper.dateTime(record.createdAt()));
        item.put("expiresAtDateTime", DynamoDbAttributeMapper.dateTime(record.expiresAt()));
        item.put("expiresAt", DynamoDbAttributeMapper.number(record.expiresAt().toEpochSecond(ZoneOffset.UTC)));
        return item;
    }

    private IdempotencyRecord toRecord(Map<String, AttributeValue> item) {
        return new IdempotencyRecord(
                DynamoDbAttributeMapper.stringValue(item.get("idempotencyKey")),
                DynamoDbAttributeMapper.stringValue(item.get("operation")),
                DynamoDbAttributeMapper.stringValue(item.get("requestHash")),
                DynamoDbAttributeMapper.stringValue(item.get("responseReference")),
                DynamoDbAttributeMapper.localDateTimeValue(item.get("createdAt")),
                DynamoDbAttributeMapper.localDateTimeValue(item.get("expiresAtDateTime"))
        );
    }
}