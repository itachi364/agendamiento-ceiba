# Diseno

## Solucion Tecnica

Se construira un backend API REST para `agendamiento-ceiba` con Java 21, Spring Boot 3.x y Maven. La solucion aplicara arquitectura hexagonal / clean architecture para aislar el dominio de frameworks, persistencia y AWS.

El despliegue objetivo sera serverless en AWS Free Tier usando API Gateway HTTP API, AWS Lambda Java y DynamoDB, definido con AWS SAM.

## Arquitectura Seleccionada

Arquitectura seleccionada: hexagonal / clean architecture.

Capas principales:

- `domain`: modelos, value objects, politicas, excepciones de dominio y puertos.
- `application`: casos de uso, servicios de aplicacion, orquestacion y transacciones logicas.
- `infrastructure`: adaptadores DynamoDB, configuracion, seed, reloj, fuente de festivos y AWS.
- `api`: controladores REST, DTOs, mappers HTTP y manejo de errores.

Reglas:

- `domain` no depende de Spring, AWS, DynamoDB ni HTTP.
- `application` depende de `domain` y puertos, no de adaptadores concretos.
- `api` llama casos de uso; no contiene logica de negocio.
- `infrastructure` implementa puertos definidos por `domain` o `application`.

## Componentes

| Componente | Responsabilidad |
|---|---|
| Modelo de dominio `Doctor` | Representar medico y validaciones basicas de dominio. |
| Modelo de dominio `Patient` | Representar paciente, documento unico y fecha de nacimiento valida. |
| Modelo de dominio `Appointment` | Representar cita, estado, cancelacion y transiciones permitidas. |
| Modelo de dominio `Penalty` | Representar penalizacion por cancelacion tardia. |
| Politica de agenda | Validar jornada, bloques de 30 minutos, domingos y festivos. |
| Puerto de proveedor de festivos | Abstraer fuente configurable de festivos. |
| Politica de conflictos de citas | Validar conflictos de medico y paciente. |
| Politica de penalizaciones | Validar cancelacion tardia y bloqueo por 3 penalizaciones en 30 dias. |
| Casos de uso de medicos | Registrar, listar y consultar medicos. |
| Casos de uso de pacientes | Registrar, consultar por ID y consultar por documento. |
| Casos de uso de citas | Reservar, consultar, listar, cancelar, reprogramar y consultar disponibilidad. |
| Adaptadores DynamoDB | Implementar persistencia para medicos, pacientes, citas y penalizaciones. |
| Controladores REST | Exponer endpoints publicos del MVP. |
| Manejador de errores | Convertir excepciones en respuestas HTTP consistentes. |
| Servicio de idempotencia | Controlar reintentos de operaciones criticas y evitar efectos secundarios duplicados. |

## Estructura De Paquetes Propuesta

```text
src/main/java/com/ceiba/agendamiento
|-- domain
|   |-- model
|   |-- policy
|   |-- exception
|   `-- port
|-- application
|   |-- usecase
|   `-- service
|-- infrastructure
|   |-- dynamodb
|   |-- persistence
|   |-- config
|   |-- holiday
|   `-- seed
`-- api
    |-- controller
    |-- dto
    |-- mapper
    `-- error
```

## Flujo De Datos

```mermaid
flowchart LR
    Cliente[Cliente HTTP / Swagger / Postman]
    Api[API Gateway / Controlador REST Spring]
    CasoUso[Caso de uso de aplicacion]
    Dominio[Politicas y modelos de dominio]
    Puerto[Puertos de repositorio y proveedores]
    Adaptador[Adaptadores DynamoDB / configuracion]
    Base[(DynamoDB)]

    Cliente --> Api
    Api --> CasoUso
    CasoUso --> Dominio
    CasoUso --> Puerto
    Puerto --> Adaptador
    Adaptador --> Base
```

## Flujo De Control

### Reserva De Cita

```mermaid
sequenceDiagram
    participant C as Cliente
    participant API as AppointmentController
    participant UC as ReserveAppointmentUseCase
    participant SP as SchedulePolicy
    participant PP as PenaltyPolicy
    participant Repo as AppointmentRepositoryPort
    participant DB as Adaptador DynamoDB

    C->>API: POST /api/appointments
    API->>UC: reserve(command)
    UC->>SP: validateSlot(scheduledAt)
    UC->>PP: validatePatientCanBook(patientId, now)
    UC->>Repo: existsDoctorConflict(doctorId, slot)
    Repo->>DB: query doctor slot
    UC->>Repo: existsPatientConflict(patientId, slot)
    Repo->>DB: query patient slot
    UC->>Repo: save(appointment)
    Repo->>DB: put item
    UC-->>API: appointment
    API-->>C: 201 Created
```

### Reprogramacion De Cita

```mermaid
sequenceDiagram
    participant C as Cliente
    participant API as AppointmentController
    participant UC as RescheduleAppointmentUseCase
    participant Cancel as CancelAppointmentUseCase
    participant Reserve as ReserveAppointmentUseCase
    participant Repo as AppointmentRepositoryPort

    C->>API: POST /api/appointments/{id}/reschedule
    API->>UC: reschedule(id, newSlot)
    UC->>Repo: findById(id)
    UC->>Cancel: cancel(oldAppointment)
    Cancel->>Repo: marcar cancelada y crear penalizacion si es tardia
    UC->>Reserve: reserve(new appointment command)
    Reserve->>Repo: validar conflictos y guardar nueva cita
    UC-->>API: resultado de reprogramacion
    API-->>C: 201 Created
```

## Interfaces Y Contratos

### Endpoints REST

| Metodo | Ruta | Respuesta Exitosa |
|---|---|---|
| POST | `/api/doctors` | `201 Created` |
| GET | `/api/doctors` | `200 OK` |
| GET | `/api/doctors/{id}` | `200 OK` |
| POST | `/api/patients` | `201 Created` |
| GET | `/api/patients/{id}` | `200 OK` |
| GET | `/api/patients/by-document/{document}` | `200 OK` |
| POST | `/api/appointments` | `201 Created` |
| GET | `/api/appointments` | `200 OK` |
| GET | `/api/appointments/{id}` | `200 OK` |
| PATCH | `/api/appointments/{id}/cancel` | `200 OK` |
| POST | `/api/appointments/{id}/reschedule` | `201 Created` |
| GET | `/api/doctors/{doctorId}/availability` | `200 OK` |

### Puertos De Dominio Y Aplicacion

| Puerto | Proposito |
|---|---|
| `DoctorRepositoryPort` | Guardar, buscar por ID y listar medicos. |
| `PatientRepositoryPort` | Guardar, buscar por ID, buscar por documento y garantizar documento unico. |
| `AppointmentRepositoryPort` | Guardar, buscar por ID, listar/filtrar citas y consultar conflictos por franja de medico/paciente. |
| `PenaltyRepositoryPort` | Guardar penalizaciones y consultar penalizaciones de un paciente en un rango de fechas. |
| `HolidayProviderPort` | Verificar si una fecha es festivo usando fuente interna configurable. |
| `ClockProvider` o `Clock` inyectado | Proveer tiempo deterministico para reglas de negocio y pruebas. |
| `IdempotencyRepositoryPort` | Registrar, consultar y cerrar solicitudes idempotentes por clave, operacion y hash de payload. |

## DTOs

Los DTOs deben estar separados de los modelos de dominio.

DTOs de solicitud esperados:

- `CreateDoctorRequest`
- `CreatePatientRequest`
- `CreateAppointmentRequest`
- `CancelAppointmentRequest` si despues se aprueba razon de cancelacion; de lo contrario la operacion sera solo por ruta.
- `RescheduleAppointmentRequest`

DTOs de respuesta esperados:

- `DoctorResponse`
- `PatientResponse`
- `AppointmentResponse`
- `AvailabilitySlotResponse`
- `ErrorResponse`

## Modelo De Dominio

### Doctor

- `id`
- `fullName`
- `specialty`
- `phone`
- `email`

### Patient

- `id`
- `fullName`
- `identityDocument`
- `phone`
- `email`
- `birthDate`

### Appointment

- `id`
- `patientId`
- `doctorId`
- `scheduledAt`
- `status`: `PROGRAMADA`, `CANCELADA`, `ATENDIDA`
- `cancelledAt`
- `createdAt`
- `updatedAt`

### Penalty

- `id`
- `patientId`
- `appointmentId`
- `createdAt`
- `reason`

## Modelo De Persistencia

DynamoDB debe disenarse desde patrones de acceso. Estrategia inicial de tablas de baja complejidad:

### Tabla Medicos

- Tabla: `Doctors`
- PK: `doctorId`
- Atributos: `fullName`, `specialty`, `phone`, `email`, `createdAt`, `updatedAt`
- Patrones de acceso: crear medico, consultar por ID y listar medicos.

### Tabla Pacientes

- Tabla: `Patients`
- PK: `patientId`
- GSI: `IdentityDocumentIndex`
  - PK: `identityDocument`
- Atributos: `fullName`, `identityDocument`, `phone`, `email`, `birthDate`, `createdAt`, `updatedAt`
- Patrones de acceso: crear paciente, consultar por ID, consultar por documento y garantizar documento unico.

### Tabla Citas

- Tabla: `Appointments`
- PK: `appointmentId`
- GSI: `DoctorScheduleIndex`
  - PK: `doctorId`
  - SK: `scheduledAt`
- GSI: `PatientScheduleIndex`
  - PK: `patientId`
  - SK: `scheduledAt`
- GSI: `StatusScheduleIndex`
  - PK: `status`
  - SK: `scheduledAt`
- Atributos: `patientId`, `doctorId`, `scheduledAt`, `status`, `cancelledAt`, `createdAt`, `updatedAt`
- Patrones de acceso: consultar por ID, validar franja de medico, validar franja de paciente, listar por medico/rango de fechas, listar por paciente/rango de fechas y filtrar por estado/rango de fechas.

### Tabla Penalties

- Tabla: `Penalties`
- PK: `penaltyId`
- GSI: `PatientPenaltyIndex`
  - PK: `patientId`
  - SK: `createdAt`
- Atributos: `appointmentId`, `patientId`, `createdAt`, `reason`
- Patrones de acceso: crear penalizacion y contar/listar penalizaciones de paciente en los ultimos 30 dias.

### Tabla IdempotencyRecords

- Tabla: `IdempotencyRecords`
- PK: `idempotencyKey`
- Atributos: `operation`, `requestHash`, `status`, `responseReference`, `createdAt`, `expiresAt`
- TTL: `expiresAt`
- Patrones de acceso: registrar solicitud idempotente, consultar resultado previo por clave, detectar payload diferente para la misma clave y limpiar claves antiguas automaticamente.

### Notas De DynamoDB

- Modo de capacidad: `PAY_PER_REQUEST`.
- Cifrado: cifrado administrado por AWS por defecto.
- TTL: no requerido para el MVP salvo aprobacion posterior para datos operativos antiguos.
- PITR/backups: documentar como endurecimiento futuro opcional para evitar costos innecesarios en el MVP.
- Idempotencia: obligatoria para reserva, cancelacion y reprogramacion de citas mediante header `Idempotency-Key`.
- La idempotencia debe usar escritura condicional en DynamoDB para registrar la clave solo si no existe.
- La misma `Idempotency-Key` con el mismo hash de payload debe devolver el mismo resultado logico sin repetir efectos secundarios.
- La misma `Idempotency-Key` con payload diferente debe rechazarse con `409 Conflict`.
- Las claves de idempotencia deben tener TTL para limpieza automatica y control de costos.

## Diseno De Idempotencia

Operaciones idempotentes obligatorias:

- `POST /api/appointments`
- `PATCH /api/appointments/{id}/cancel`
- `POST /api/appointments/{id}/reschedule`

Reglas de diseno:

- El cliente debe enviar `Idempotency-Key` en operaciones criticas de citas.
- La API calcula un hash estable del payload y de los parametros relevantes de la operacion.
- Si la clave no existe, se registra en `IdempotencyRecords` con estado inicial y se ejecuta la operacion.
- Si la clave existe con el mismo hash y la operacion ya fue completada, se devuelve el resultado logico previamente registrado.
- Si la clave existe con hash diferente, se responde `409 Conflict` sin ejecutar nuevos efectos secundarios.
- Si una ejecucion queda en estado intermedio por error, el diseno debe permitir detectar y responder de forma controlada sin crear duplicados.
- El TTL debe limpiar claves antiguas para limitar almacenamiento y costo.

## Manejo De Errores

Usar `@ControllerAdvice` para mapear excepciones esperadas.

| Caso | HTTP |
|---|---|
| Error de Bean Validation | `400 Bad Request` |
| Entrada de negocio invalida | `400 Bad Request` |
| Medico, paciente o cita no encontrada | `404 Not Found` |
| Conflicto de franja de medico | `409 Conflict` |
| Conflicto de franja de paciente | `409 Conflict` |
| Documento de paciente duplicado | `409 Conflict` |
| Agendamiento bloqueado por penalizaciones | `409 Conflict` |
| Reutilizacion de `Idempotency-Key` con payload diferente | `409 Conflict` |
| Unexpected error | `500 Internal Server Error` |

Forma de respuesta:

```json
{
  "timestamp": "2026-06-10T10:15:30Z",
  "status": 409,
  "error": "Conflict",
  "code": "APPOINTMENT_SLOT_NOT_AVAILABLE",
  "message": "El medico ya tiene una cita programada en esta franja horaria.",
  "path": "/api/appointments"
}
```

## Consideraciones De Seguridad

- Los endpoints del MVP son publicos.
- Autenticacion y autorizacion quedan fuera de alcance.
- Opciones futuras: JWT, OAuth2 o Amazon Cognito.
- Validar cuerpo, query params y path params.
- No exponer stack traces ni detalles internos de persistencia.
- No commitear secretos, credenciales AWS, tokens Sonar ni archivos `.env` reales.
- Usar placeholders en `.env.example` cuando se cree la documentacion de variables.
- IAM en AWS debe seguir minimo privilegio para acceso a DynamoDB.

## Consideraciones De Observabilidad

- Usar logs estructurados cuando sea practico.
- Incluir identificadores seguros de solicitud/correlacion cuando esten disponibles.
- No registrar secretos ni datos personales excesivos.
- Configurar CloudWatch Logs con retencion de 7 dias en SAM.
- Considerar endpoint de salud con Spring Boot Actuator solo si la dependencia y el endpoint son aprobados en implementacion.

## Consideraciones De Rendimiento

- DynamoDB en capacidad bajo demanda para el MVP de bajo trafico.
- Consultar por patrones indexados y evitar scans en flujos principales.
- La generacion de disponibilidad debe operar sobre rangos solicitados acotados.
- Propuesta de memoria Lambda por defecto: 1024 MB.
- Propuesta de timeout Lambda: 20 a 30 segundos.

## Estrategia De Pruebas

### Pruebas Unitarias

Herramientas: JUnit 5, AssertJ, Mockito.

Objetivos:

- Generacion de franjas de agenda.
- Horarios laborales y limites de 30 minutos.
- Rechazo de domingos y festivos configurables.
- Conflicto de franja de medico.
- Conflicto de franja de paciente.
- Penalizacion por cancelacion tardia.
- Bloqueo de agendamiento con 3 penalizaciones en los ultimos 30 dias.
- Orquestacion de reprogramacion.
- Idempotencia para reserva, cancelacion y reprogramacion con mismo payload.
- Rechazo de reutilizacion de `Idempotency-Key` con payload diferente.

Cobertura: 100% branch coverage para logica de negocio generada o modificada.

### Pruebas De Integracion

Herramientas: Spring Boot Test, Testcontainers con DynamoDB Local o LocalStack, perfil `test`.

Objetivos:

- Crear y consultar medico.
- Crear paciente y garantizar documento unico.
- Crear cita con medico y paciente existentes.
- Rechazar franja ocupada.
- Cancelar y registrar penalizacion si es tardia.
- La disponibilidad excluye franjas ocupadas.
- La persistencia idempotente evita duplicados ante reintentos de la misma operacion.

### Pruebas De API / Contrato HTTP

Herramientas: MockMvc o RestAssured.

Objetivos:

- Codigos HTTP esperados.
- Formato de respuesta de error.
- Validacion de payload.
- Ejemplos representativos de request/response.
- Validacion del header `Idempotency-Key` en operaciones criticas de citas.
- Respuesta `409 Conflict` cuando se reutiliza una clave con payload diferente.

### Pruebas De Flujos Criticos Backend

Objetivos:

- Registrar paciente -> consultar disponibilidad -> crear cita -> listar citas.
- Crear cita -> cancelar tarde -> registrar penalizacion.
- Registrar 3 penalizaciones -> intentar agendar -> recibir `409`.
- Crear cita -> reprogramar -> verificar cita anterior cancelada y nueva cita programada.
- Reintentar reserva, cancelacion y reprogramacion con la misma `Idempotency-Key` -> verificar que no hay duplicados.

### Pruebas De Arquitectura

Herramienta: ArchUnit.

Reglas:

- `domain` no depende de `infrastructure`.
- `domain` no depende de Spring.
- `api` no accede directamente a repositorios de infraestructura.
- Los controladores llaman solo casos de uso o servicios de aplicacion.

## Estrategia De SonarQube Y Cobertura

- `projectKey` de Sonar: `agendamiento-ceiba`.
- Configuracion propuesta: JaCoCo con Maven mas `sonar-project.properties` portable.
- Ruta del reporte de cobertura: `target/site/jacoco/jacoco.xml`.
- Comando de analisis:

```bash
mvn clean verify sonar:sonar
```

- Variables de entorno requeridas con placeholders:
  - `SONAR_HOST_URL`
  - `SONAR_TOKEN`
  - `SONAR_PROJECT_KEY`

No se deben commitear tokens reales de Sonar ni secretos del servidor.

## Diseno De Infraestructura

Herramienta IaC: AWS SAM.

Ruta esperada:

```text
infrastructure/
`-- sam/
    `-- template.yaml
```

Recursos:

- AWS Lambda para API Java con Spring Boot.
- API Gateway HTTP API.
- Tablas DynamoDB: `Doctors`, `Patients`, `Appointments`, `Penalties`, `IdempotencyRecords`.
- Rol IAM con permisos minimos sobre DynamoDB.
- CloudWatch Logs con retencion de 7 dias.
- Variables de entorno para nombres de tablas.

Controles de costo:

- DynamoDB `PAY_PER_REQUEST`.
- No NAT Gateway.
- No Load Balancer.
- No RDS.
- No ECS Fargate.
- No Elastic IP.
- Recomendar AWS Budget manual de 1 USD.

## Diseno De CI/CD

Ruta futura del workflow:

```text
.github/workflows/ci.yml
```

Comando minimo:

```bash
mvn clean verify
```

El workflow debe ejecutar build, pruebas unitarias, pruebas de integracion, pruebas de API, pruebas de flujos, pruebas ArchUnit y verificacion de cobertura.

## Diagramas

### Contexto Cloud

```mermaid
flowchart TD
    Usuario[Cliente HTTP / Swagger / Postman]
    Gateway[Amazon API Gateway HTTP API]
    Lambda[AWS Lambda Java 21 Spring Boot]
    Dynamo[(Amazon DynamoDB)]
    Logs[CloudWatch Logs]

    Usuario --> Gateway
    Gateway --> Lambda
    Lambda --> Dynamo
    Lambda --> Logs
```

### Arquitectura Hexagonal

```mermaid
flowchart TB
    subgraph API[Adaptadores de entrada]
      Controllers[Controladores REST y mappers DTO]
    end

    subgraph App[Capa de aplicacion]
      UseCases[Casos de uso]
    end

    subgraph Domain[Capa de dominio]
      Models[Modelos]
      Policies[Politicas]
      Ports[Puertos]
    end

    subgraph Infra[Adaptadores de salida]
      DynamoAdapters[Adaptadores DynamoDB]
      HolidayAdapter[Adaptador configurable de festivos]
      ClockAdapter[Adaptador de Clock]
    end

    Controllers --> UseCases
    UseCases --> Models
    UseCases --> Policies
    UseCases --> Ports
    Ports --> DynamoAdapters
    Ports --> HolidayAdapter
    Ports --> ClockAdapter
```








