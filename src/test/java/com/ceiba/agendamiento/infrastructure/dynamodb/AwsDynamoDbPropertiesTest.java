package com.ceiba.agendamiento.infrastructure.dynamodb;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AwsDynamoDbPropertiesTest {

    @Test
    void hasDefaultsAndDetectsMissingEndpoint() {
        DynamoDbProperties properties = new DynamoDbProperties();

        assertThat(properties.getRegion()).isEqualTo("us-east-1");
        assertThat(properties.getDoctorsTable()).isEqualTo("Doctors");
        assertThat(properties.getPatientsTable()).isEqualTo("Patients");
        assertThat(properties.getAppointmentsTable()).isEqualTo("Appointments");
        assertThat(properties.getPenaltiesTable()).isEqualTo("Penalties");
        assertThat(properties.getIdempotencyTable()).isEqualTo("IdempotencyRecords");
        assertThat(properties.hasEndpoint()).isFalse();
    }

    @Test
    void updatesValuesAndDetectsConfiguredEndpoint() {
        DynamoDbProperties properties = new DynamoDbProperties();

        properties.setRegion("us-west-2");
        properties.setEndpoint("http://localhost:8000");
        properties.setDoctorsTable("DoctorsDev");
        properties.setPatientsTable("PatientsDev");
        properties.setAppointmentsTable("AppointmentsDev");
        properties.setPenaltiesTable("PenaltiesDev");
        properties.setIdempotencyTable("IdempotencyDev");

        assertThat(properties.getRegion()).isEqualTo("us-west-2");
        assertThat(properties.getEndpoint()).isEqualTo("http://localhost:8000");
        assertThat(properties.getDoctorsTable()).isEqualTo("DoctorsDev");
        assertThat(properties.getPatientsTable()).isEqualTo("PatientsDev");
        assertThat(properties.getAppointmentsTable()).isEqualTo("AppointmentsDev");
        assertThat(properties.getPenaltiesTable()).isEqualTo("PenaltiesDev");
        assertThat(properties.getIdempotencyTable()).isEqualTo("IdempotencyDev");
        assertThat(properties.hasEndpoint()).isTrue();
    }

    @Test
    void treatsBlankEndpointAsMissing() {
        DynamoDbProperties properties = new DynamoDbProperties();
        properties.setEndpoint(" ");

        assertThat(properties.hasEndpoint()).isFalse();
    }
}