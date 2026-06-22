# Requerimientos

## Contexto

MediSalud necesita digitalizar el agendamiento de citas medicas que hoy se realiza por telefono. El MVP sera un backend API REST para registrar medicos y pacientes, consultar disponibilidad, reservar, cancelar, listar y reprogramar citas medicas.

El repositorio publico se llamara `agendamiento-ceiba`.

## Planteamiento Del Problema

El proceso manual actual genera conflictos de horarios, duplicidad de citas y poco control sobre cancelaciones. El sistema debe aplicar reglas de agenda medica de forma consistente, permitir pruebas automatizadas completas y quedar preparado para despliegue serverless de bajo costo en AWS.

## Objetivo

Construir una API REST con Java 21 y Spring Boot 3.x, usando arquitectura hexagonal / clean architecture, DynamoDB como persistencia cloud serverless, AWS SAM como infraestructura como codigo, pruebas automatizadas y documentacion clara.

## Alcance Funcional

- Registrar medicos.
- Registrar pacientes.
- Reservar citas medicas.
- Consultar disponibilidad de medicos por rango de fechas.
- Cancelar citas y registrar penalizaciones tardias.
- Listar citas con filtros.
- Reprogramar citas como operacion compuesta.
- Cargar medicos iniciales de ejemplo.

## Fuera De Alcance

- Frontend.
- Autenticacion y autorizacion para el MVP.
- Integracion con APIs externas de festivos.
- Recursos cloud de costo innecesario como NAT Gateway, Load Balancer, RDS, ECS Fargate o Elastic IP.
- Commit, push, creacion de repositorio remoto o despliegue sin confirmacion explicita.

## Interesados

- Clinica MediSalud.
- Personal administrativo que agenda citas.
- Pacientes que requieren citas medicas.
- Equipo tecnico responsable de mantenimiento, pruebas y despliegue.

## Requerimientos Funcionales

| ID | Requerimiento | Prioridad |
|---|---|---|
| RF-01 | El sistema debe permitir registrar medicos con ID unico, nombre completo obligatorio entre 3 y 100 caracteres, especialidad obligatoria, telefono opcional con minimo 7 digitos y email opcional valido. | Obligatorio |
| RF-01.1 | El sistema debe incluir carga inicial de medicos de ejemplo: Dra. Maria Gonzalez, Dr. Carlos Ruiz y Dra. Ana Lopez. | Obligatorio |
| RF-02 | El sistema debe permitir registrar pacientes con ID unico, nombre completo obligatorio entre 3 y 100 caracteres, documento de identidad obligatorio y unico con minimo 7 caracteres, telefono obligatorio con minimo 7 digitos, email obligatorio valido y fecha de nacimiento opcional. | Obligatorio |
| RF-03 | El sistema debe permitir reservar una cita con ID unico, paciente registrado, medico registrado, fecha y hora ISO 8601 y estado inicial `PROGRAMADA`. | Obligatorio |
| RF-04 | El sistema debe permitir consultar disponibilidad de un medico por `medicoId`, `fechaInicio` y `fechaFin`, devolviendo franjas disponibles de 30 minutos y excluyendo citas programadas. | Obligatorio |
| RF-05 | El sistema debe permitir cancelar una cita programada, cambiar su estado a `CANCELADA`, registrar fecha/hora de cancelacion y aplicar penalizacion tardia cuando corresponda. | Obligatorio |
| RF-06 | El sistema debe permitir listar citas con filtros opcionales por `medicoId`, `pacienteId`, `estado`, `fechaInicio` y `fechaFin`. | Obligatorio |
| RF-07 | El sistema debe permitir reprogramar una cita cancelando la cita anterior, aplicando penalizacion si corresponde y creando una nueva cita con validaciones completas. | Obligatorio |

## Requerimientos No Funcionales

| ID | Requerimiento | Prioridad |
|---|---|---|
| RNF-01 | El backend debe implementarse con Java 21, Spring Boot 3.x y Maven. | Obligatorio |
| RNF-02 | La arquitectura debe ser hexagonal / clean architecture, separando dominio, aplicacion, infraestructura y API. | Obligatorio |
| RNF-03 | El dominio no debe depender de Spring, AWS, DynamoDB, HTTP ni frameworks externos. | Obligatorio |
| RNF-04 | La persistencia cloud preferida debe ser DynamoDB, disenada desde patrones de acceso. | Obligatorio |
| RNF-05 | La infraestructura debe definirse con AWS SAM para Lambda, API Gateway HTTP API, DynamoDB, CloudWatch Logs e IAM minimo. | Obligatorio |
| RNF-06 | El sistema debe priorizar AWS Free Tier y bajo costo operativo. | Obligatorio |
| RNF-07 | Las respuestas de error HTTP deben ser consistentes y no exponer detalles internos sensibles. | Obligatorio |
| RNF-08 | Deben existir pruebas unitarias, de integracion, API/contrato HTTP, flujos criticos backend y arquitectura. | Obligatorio |
| RNF-09 | La logica de negocio nueva o modificada debe apuntar a 100% branch coverage. | Obligatorio |
| RNF-10 | El proyecto debe proponer configuracion SonarQube portable si no existe configuracion previa. | Obligatorio |
| RNF-11 | El repositorio publico no debe contener secretos, tokens, credenciales ni `.env` reales. | Obligatorio |
| RNF-12 | La documentacion debe explicar ejecucion local, pruebas, endpoints, variables de entorno, costos y despliegue AWS. | Obligatorio |
| RNF-13 | No se debe implementar frontend. | Obligatorio |
| RNF-14 | Las operaciones criticas de citas deben ser idempotentes para controlar reintentos o procesos duplicados. | Obligatorio |

## Reglas De Negocio

| ID | Regla |
|---|---|
| RN-01 | La atencion es de lunes a viernes de 08:00 a 18:00, sabados de 08:00 a 13:00, y no hay atencion domingos ni festivos. |
| RN-01.1 | Las citas solo pueden programarse en franjas exactas de 30 minutos. |
| RN-01.2 | Los festivos del MVP se gestionaran con una fuente configurable interna, como archivo de configuracion, seed inicial o tabla configurable. No se integrara API externa de festivos. |
| RN-01.3 | La validacion de festivos debe quedar desacoplada mediante puerto o servicio de dominio para permitir reemplazar la fuente en el futuro. |
| RN-02 | Un medico no puede tener dos citas programadas en la misma franja de 30 minutos. La respuesta preferida es HTTP `409 Conflict`. |
| RN-03 | No se aceptan fechas de nacimiento futuras. Si no se proporciona fecha de nacimiento al agendar, se asume edad 0. |
| RN-04 | Un paciente no puede tener dos citas programadas en la misma franja, sin importar el medico o especialidad. |
| RN-05 | Si una cita se cancela con menos de 2 horas de antelacion, se registra una penalizacion. |
| RN-05.1 | Un paciente con 3 o mas penalizaciones en los ultimos 30 dias no puede agendar nuevas citas. |
| RN-05.2 | La restriccion se mantiene hasta que transcurran los 30 dias desde las penalizaciones aplicables. |
| RN-06 | La reprogramacion debe cancelar la cita anterior, aplicar penalizacion si corresponde, crear una nueva cita y validar disponibilidad, conflictos de paciente y bloqueo por penalizaciones. |
| RN-07 | Las operaciones criticas de citas deben soportar idempotencia mediante `Idempotency-Key` para evitar duplicados ante reintentos del cliente, API Gateway, Lambda o procesos concurrentes. |
| RN-07.1 | Reutilizar la misma `Idempotency-Key` con el mismo payload debe devolver el mismo resultado logico sin repetir efectos secundarios. |
| RN-07.2 | Reutilizar la misma `Idempotency-Key` con un payload diferente debe rechazarse con error claro, preferiblemente HTTP `409 Conflict`. |
| RN-07.3 | La informacion de idempotencia debe persistirse en DynamoDB con TTL para limpieza automatica de claves antiguas. |

## Alcance De La API

### Medicos

- `POST /api/doctors`
- `GET /api/doctors`
- `GET /api/doctors/{id}`

### Pacientes

- `POST /api/patients`
- `GET /api/patients/{id}`
- `GET /api/patients/by-document/{document}`

### Citas

- `POST /api/appointments`
- `GET /api/appointments`
- `GET /api/appointments/{id}`
- `PATCH /api/appointments/{id}/cancel`
- `POST /api/appointments/{id}/reschedule`
- `GET /api/doctors/{doctorId}/availability?startDate=YYYY-MM-DD&endDate=YYYY-MM-DD`

## Patrones De Acceso En DynamoDB

El diseno de persistencia debe soportar al menos:

- Registrar medicos.
- Consultar medico por ID.
- Registrar pacientes.
- Consultar paciente por ID.
- Consultar paciente por documento unico.
- Reservar cita.
- Consultar cita por ID.
- Validar duplicidad de cita por medico y franja horaria.
- Validar conflicto de paciente por franja horaria, sin importar medico.
- Consultar disponibilidad de medico por rango de fechas.
- Listar citas por medico y rango de fechas.
- Listar citas por paciente y rango de fechas.
- Filtrar citas por estado.
- Registrar cancelaciones.
- Consultar penalizaciones de paciente en los ultimos 30 dias.
- Reprogramar cita aplicando cancelacion de cita anterior y creacion de nueva cita.
- Registrar y consultar claves de idempotencia para operaciones criticas de citas.
- Evitar efectos secundarios duplicados en reintentos de reserva, cancelacion y reprogramacion.

## Restricciones

- No mutar archivos, instalar dependencias, formatear, crear rama, hacer commit, push o desplegar sin confirmacion explicita.
- No implementar codigo antes de aprobar `requirements.md`, `design.md` y `tasks.md`.
- No inventar reglas fuera de este documento, `initial_instructions.md` y decisiones aprobadas por el usuario.
- Usar `Clock` inyectable para reglas de tiempo.
- Mantener todos los endpoints publicos para el MVP.
- Documentar autenticacion con JWT, OAuth2 o Amazon Cognito solo como mejora futura.

## Dependencias

- Java 21.
- Spring Boot 3.x.
- Maven.
- Spring Web.
- Bean Validation.
- springdoc-openapi.
- AWS Lambda Java runtime compatible.
- AWS SAM CLI para empaquetado/despliegue.
- DynamoDB / DynamoDB Local o LocalStack para desarrollo y pruebas.
- JUnit 5, AssertJ, Mockito.
- Spring Boot Test.
- Testcontainers con DynamoDB Local o LocalStack.
- MockMvc o RestAssured.
- ArchUnit.
- JaCoCo.
- SonarQube/SonarCloud via placeholders seguros.

## Criterios De Aceptacion

| ID | Criterio | Requerimiento Relacionado |
|---|---|---|
| CA-001 | Al registrar un medico valido, la API responde `201 Created` y permite consultarlo por ID. | RF-01 |
| CA-002 | Al registrar un medico con nombre invalido, especialidad ausente, telefono invalido o email invalido, la API responde `400 Bad Request` con formato de error consistente. | RF-01 |
| CA-003 | Al iniciar la aplicacion, los tres medicos de ejemplo quedan disponibles sin duplicarse por reinicios. | RF-01.1 |
| CA-004 | Al registrar un paciente valido, la API responde `201 Created` y permite consultarlo por ID y documento. | RF-02 |
| CA-005 | Al registrar un paciente con documento ya existente, la API responde `409 Conflict`. | RF-02 |
| CA-006 | Al registrar o usar una fecha de nacimiento futura, la API rechaza la operacion con `400 Bad Request`. | RF-02, RN-03 |
| CA-007 | Al reservar cita con medico y paciente existentes en una franja valida y disponible, la API responde `201 Created` y estado `PROGRAMADA`. | RF-03 |
| CA-008 | Al reservar cita fuera del horario laboral, en domingo, festivo configurable o fuera de bloque de 30 minutos, la API responde `400 Bad Request`. | RF-03, RN-01 |
| CA-009 | Al reservar cita para un medico con la franja ya ocupada por otra cita programada, la API responde `409 Conflict`. | RF-03, RN-02 |
| CA-010 | Al reservar cita para un paciente que ya tiene otra cita programada en la misma franja, la API responde `409 Conflict` aunque el medico sea diferente. | RF-03, RN-04 |
| CA-011 | Al consultar disponibilidad de un medico en un rango, la API devuelve franjas de 30 minutos dentro del horario laboral y excluye las ocupadas por citas programadas. | RF-04 |
| CA-012 | Al cancelar una cita programada con 2 horas o mas de antelacion, queda en estado `CANCELADA`, registra `cancelledAt` y no crea penalizacion. | RF-05, RN-05 |
| CA-013 | Al cancelar una cita programada con menos de 2 horas de antelacion, queda en estado `CANCELADA`, registra `cancelledAt` y crea penalizacion. | RF-05, RN-05 |
| CA-014 | Al intentar agendar con 3 o mas penalizaciones vigentes en los ultimos 30 dias, la API responde `409 Conflict`. | RF-03, RN-05.1 |
| CA-015 | Al listar citas con filtros opcionales, la API devuelve solo citas que cumplen medico, paciente, estado y rango solicitado. | RF-06 |
| CA-016 | Al reprogramar una cita, la cita anterior queda cancelada, se aplica penalizacion si corresponde y se crea una nueva cita programada si todas las validaciones pasan. | RF-07, RN-06 |
| CA-017 | Si la nueva franja de reprogramacion no esta disponible o genera conflicto de paciente, la API responde `409 Conflict` y no crea una cita nueva inconsistente. | RF-07, RN-06 |
| CA-018 | Los errores HTTP siguen el formato documentado con `timestamp`, `status`, `error`, `code`, `message` y `path`. | RNF-07 |
| CA-019 | El dominio y los casos de uso no dependen de Spring, AWS, DynamoDB ni controladores HTTP. | RNF-02, RNF-03 |
| CA-020 | Las pruebas unitarias cubren 100% de branches de la logica de negocio nueva o modificada. | RNF-08, RNF-09 |
| CA-021 | El proyecto ejecuta `mvn clean verify` con unitarias, integracion, API/contrato, flujos criticos y arquitectura. | RNF-08 |
| CA-022 | La documentacion explica ejecucion local, pruebas, Swagger, Sonar, variables seguras y despliegue AWS SAM Free Tier. | RNF-12 |
| CA-023 | La infraestructura SAM define Lambda, API Gateway HTTP API, tablas DynamoDB, variables, IAM minimo y logs con retencion limitada. | RNF-05, RNF-06 |
| CA-024 | No existen secretos, tokens, credenciales ni `.env` reales en el repositorio. | RNF-11 |
| CA-025 | Al repetir una reserva con la misma `Idempotency-Key` y el mismo payload, la API devuelve el mismo resultado logico sin crear una cita duplicada. | RF-03, RN-07, RNF-14 |
| CA-026 | Al repetir una cancelacion o reprogramacion con la misma `Idempotency-Key` y el mismo payload, la API devuelve el mismo resultado logico sin duplicar penalizaciones ni crear citas adicionales. | RF-05, RF-07, RN-07, RNF-14 |
| CA-027 | Al reutilizar una `Idempotency-Key` con payload diferente, la API responde `409 Conflict` y no ejecuta nuevos efectos secundarios. | RN-07, RNF-14 |

## Notas De Trazabilidad

- Cada tarea de `tasks.md` debe referenciar al menos un RF/RN/CA.
- Cada regla de negocio critica debe tener prueba unitaria y al menos una prueba de flujo o API cuando aplique.
- La fuente de festivos debe permanecer intercambiable mediante puerto o servicio desacoplado.
- La autenticacion queda documentada como mejora futura, no como implementacion del MVP.





