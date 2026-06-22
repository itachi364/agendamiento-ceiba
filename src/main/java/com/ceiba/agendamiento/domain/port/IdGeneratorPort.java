package com.ceiba.agendamiento.domain.port;

@FunctionalInterface
public interface IdGeneratorPort {

    String newId();
}