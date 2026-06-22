package com.ceiba.agendamiento.infrastructure.dynamodb;

import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

import static org.assertj.core.api.Assertions.assertThat;

class AwsDynamoDbConfigurationTest {

    @Test
    void buildsClientWithDefaultCredentialsProviderWhenEndpointIsMissing() {
        DynamoDbProperties properties = new DynamoDbProperties();
        properties.setRegion("us-east-1");
        DynamoDbClient client = new DynamoDbConfiguration().dynamoDbClient(properties);

        assertThat(client.serviceName()).isEqualTo("dynamodb");
        client.close();
    }

    @Test
    void buildsClientWithLocalEndpointWhenEndpointIsConfigured() {
        DynamoDbProperties properties = new DynamoDbProperties();
        properties.setRegion("us-east-1");
        properties.setEndpoint("http://localhost:8000");
        DynamoDbClient client = new DynamoDbConfiguration().dynamoDbClient(properties);

        assertThat(client.serviceName()).isEqualTo("dynamodb");
        client.close();
    }
}