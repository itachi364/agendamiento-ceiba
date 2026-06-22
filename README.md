# agendamiento-ceiba

Backend API REST para agendamiento de citas medicas, construido con Java 21, Spring Boot 3.x y arquitectura hexagonal / clean architecture.

## Alcance

- API REST publica para el MVP, sin autenticacion ni frontend.
- Registro y consulta de medicos.
- Carga inicial idempotente de tres medicos de ejemplo.
- Registro y consulta de pacientes por ID y documento.
- Reserva, consulta, listado, cancelacion y reprogramacion de citas.
- Validacion de agenda por horarios, bloques de 30 minutos, domingos y festivos configurables.
- Penalizaciones por cancelacion tardia y bloqueo por 3 penalizaciones en 30 dias.
- Idempotencia para reserva, cancelacion y reprogramacion mediante `Idempotency-Key`.
- Persistencia configurable en memoria o DynamoDB.

## Arquitectura

La solucion separa dominio, aplicacion, API e infraestructura.

```text
src/main/java/com/ceiba/agendamiento
|-- domain
|-- application
|-- api
`-- infrastructure
```

Reglas principales:

- El dominio no depende de Spring, HTTP ni AWS.
- Los casos de uso dependen de puertos.
- Los adaptadores DynamoDB implementan puertos de salida.
- Los controladores no contienen reglas de negocio.

## Requisitos

- Java 21
- Maven 3.9+
- Docker, solo para `mvn verify -Pintegration-tests -DrunDockerIT=true`
- AWS SAM CLI, solo para validar o desplegar infraestructura
- SonarQube/SonarCloud opcional con `SONAR_TOKEN`

## Ejecucion local

Por defecto la aplicacion usa persistencia en memoria.

```bash
mvn spring-boot:run
```

Swagger UI queda disponible en:

```text
http://localhost:8080/swagger-ui.html
```

Para usar DynamoDB real o local, configurar variables:

```bash
APP_PERSISTENCE_TYPE=dynamodb
AWS_REGION=us-east-1
DYNAMODB_ENDPOINT=http://localhost:8000
DYNAMODB_DOCTORS_TABLE=Doctors
DYNAMODB_PATIENTS_TABLE=Patients
DYNAMODB_APPOINTMENTS_TABLE=Appointments
DYNAMODB_PENALTIES_TABLE=Penalties
DYNAMODB_IDEMPOTENCY_TABLE=IdempotencyRecords
HOLIDAY_DATES=2026-01-01,2026-12-25
```

No se deben commitear secretos ni archivos `.env` reales.

## Pruebas

Suite principal:

```bash
mvn verify -Dspring-boot.repackage.skip=true
```

Pruebas de integracion con DynamoDB en LocalStack/Testcontainers:

```bash
mvn verify -Pintegration-tests -DrunDockerIT=true -Dspring-boot.repackage.skip=true
```

La suite principal ejecuta pruebas unitarias, API, flujos, arquitectura y verificacion JaCoCo. El objetivo configurado es 100% branch coverage para el bundle validado por JaCoCo.

## SonarQube

El `projectKey` es `agendamiento-ceiba`.

```bash
mvn clean verify sonar:sonar -Dsonar.host.url=$SONAR_HOST_URL -Dsonar.token=$SONAR_TOKEN
```

`SONAR_TOKEN` debe existir solo como variable de entorno o secreto de CI.

## Despliegue AWS SAM

La infraestructura esta en `infrastructure/sam/template.yaml` e incluye:

- API Gateway HTTP API.
- Lambda Java 21.
- DynamoDB `PAY_PER_REQUEST`.
- GSIs para patrones de consulta del MVP.
- TTL en `IdempotencyRecords`.
- CloudWatch Logs con retencion de 7 dias.
- IAM limitado a las tablas del stack.

Validar template:

```bash
sam validate --template-file infrastructure/sam/template.yaml
```

Empaquetar la aplicacion antes de desplegar:

```bash
mvn clean package -DskipTests
sam deploy --guided --template-file infrastructure/sam/template.yaml
```

Para bajo costo en Free Tier se evita NAT Gateway, Load Balancer, RDS, ECS/Fargate y recursos siempre encendidos. Se recomienda crear manualmente un AWS Budget de 1 USD para alertas tempranas.

## Variables de entorno

Ver `.env.example` para placeholders seguros. No hay credenciales reales en el repositorio.

## Estado Git

No hacer commit ni push sin confirmacion explicita.
## Documentacion

- [Arquitectura](docs/architecture.md)
- [Ejemplos de API](docs/api-examples.md)
- [Estrategia de pruebas](docs/testing-strategy.md)
- [Despliegue AWS SAM](docs/deployment-aws.md)

## Licencia

MIT. Ver `LICENSE`.
