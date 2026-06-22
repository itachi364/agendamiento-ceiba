# Estrategia De Pruebas

El proyecto sigue Spec Driven Development y cubre criterios de aceptacion con pruebas unitarias, API/contrato HTTP, flujos criticos, arquitectura e integracion opcional con DynamoDB Local/LocalStack.

## Comando Principal

```bash
mvn verify -Dspring-boot.repackage.skip=true
```

Este comando ejecuta pruebas unitarias, pruebas API con MockMvc, pruebas de flujos criticos, pruebas ArchUnit y verificacion JaCoCo.

## Cobertura

- Objetivo: 100% branch coverage para logica de negocio generada o modificada.
- Reporte XML: `target/site/jacoco/jacoco.xml`.
- Reporte HTML: `target/site/jacoco/index.html`.

## Pruebas De Integracion DynamoDB

Las pruebas contra LocalStack/Testcontainers requieren Docker activo y se ejecutan con:

```bash
mvn verify -Pintegration-tests -DrunDockerIT=true -Dspring-boot.repackage.skip=true
```

Sin `-DrunDockerIT=true`, el perfil compila la suite de integracion y omite las pruebas que requieren Docker.

## SonarQube

El proyecto incluye `sonar-project.properties` con `sonar.projectKey=agendamiento-ceiba`.

```bash
mvn clean verify sonar:sonar -Dsonar.host.url=$SONAR_HOST_URL -Dsonar.token=$SONAR_TOKEN
```

`SONAR_TOKEN` debe existir solo como variable de entorno o secreto de CI. Nunca debe guardarse en el repositorio.