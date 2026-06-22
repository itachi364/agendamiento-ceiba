package com.ceiba.agendamiento.infrastructure.dynamodb;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.dynamodb")
public class DynamoDbProperties {

    private String region = "us-east-1";
    private String endpoint;
    private String doctorsTable = "Doctors";
    private String patientsTable = "Patients";
    private String appointmentsTable = "Appointments";
    private String penaltiesTable = "Penalties";
    private String idempotencyTable = "IdempotencyRecords";

    public String getRegion() {
        return region;
    }

    public void setRegion(String region) {
        this.region = region;
    }

    public String getEndpoint() {
        return endpoint;
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }

    public String getDoctorsTable() {
        return doctorsTable;
    }

    public void setDoctorsTable(String doctorsTable) {
        this.doctorsTable = doctorsTable;
    }

    public String getPatientsTable() {
        return patientsTable;
    }

    public void setPatientsTable(String patientsTable) {
        this.patientsTable = patientsTable;
    }

    public String getAppointmentsTable() {
        return appointmentsTable;
    }

    public void setAppointmentsTable(String appointmentsTable) {
        this.appointmentsTable = appointmentsTable;
    }

    public String getPenaltiesTable() {
        return penaltiesTable;
    }

    public void setPenaltiesTable(String penaltiesTable) {
        this.penaltiesTable = penaltiesTable;
    }

    public String getIdempotencyTable() {
        return idempotencyTable;
    }

    public void setIdempotencyTable(String idempotencyTable) {
        this.idempotencyTable = idempotencyTable;
    }

    public boolean hasEndpoint() {
        return endpoint != null && !endpoint.isBlank();
    }
}