# Initial Instructions - SDD

## Proyecto

**Nombre del repositorio:** `agendamiento-ceiba`  
**Visibilidad:** repositorio publico en GitHub  
**Tipo de sistema:** Backend API REST  
**Dominio:** Sistema de agendamiento de citas medicas para la clinica MediSalud  
**Tecnologia base requerida:** Java con Spring Boot 3.x  
**Frontend:** No requerido

Este documento define las instrucciones iniciales para construir el proyecto usando un enfoque SDD, manteniendo trazabilidad entre requerimientos, diseno, tareas, pruebas y despliegue.

---

## Contexto funcional

MediSalud necesita digitalizar su proceso de agendamiento de citas medicas. Actualmente las reservas se hacen por telefono, lo que genera conflictos de horarios, citas duplicadas y poco control sobre cancelaciones. El MVP debe permitir registrar medicos, registrar pacientes, reservar citas, consultar disponibilidad, cancelar citas con penalizacion, listar citas y soportar reprogramacion.

El sistema debe ser robusto, mantenible y preparado para evolucionar, aunque el alcance inicial sea un MVP backend.

---

## Objetivo tecnico

Construir una API REST con Spring Boot 3.x que implemente las reglas de negocio del agendamiento medico, con arquitectura limpia, pruebas automatizadas, manejo consistente de errores, documentacion clara y despliegue serverless en AWS mediante infraestructura como codigo.

---

## Alcance funcional obligatorio

### RF-01 - Registro de medicos

El sistema debe permitir registrar medicos con:

- ID unico autogenerado o UUID.
- Nombre completo obligatorio, entre 3 y 100 caracteres.
- Especialidad obligatoria.
- Telefono opcional, con formato minimo de 7 digitos.
- Email opcional, con formato valido.

Debe incluir carga inicial con los medicos de ejemplo:

| ID | Nombre | Especialidad | Telefono | Email |
|---|---|---|---|---|
| 1 | Dra. Maria Gonzalez | Cardiologia | 555-1001 | maria.gonzalez@medisalud.com |
| 2 | Dr. Carlos Ruiz | Pediatria | 555-1002 | carlos.ruiz@medisalud.com |
| 3 | Dra. Ana Lopez | Dermatologia | 555-1003 | ana.lopez@medisalud.com |

### RF-02 - Registro de pacientes

El sistema debe permitir registrar pacientes con:

- ID unico autogenerado o UUID.
- Nombre completo obligatorio, entre 3 y 100 caracteres.
- Documento de identidad obligatorio y unico, minimo 7 caracteres.
- Telefono obligatorio, minimo 7 digitos.
- Email obligatorio, formato valido.
- Fecha de nacimiento opcional para soportar la regla RN-03.

### RF-03 - Reserva de citas

El sistema debe permitir reservar una cita con:

- ID unico autogenerado.
- Paciente registrado.
- Medico registrado.
- Fecha y hora en formato ISO 8601.
- Estado inicial `PROGRAMADA`.

### RF-04 - Consulta de citas disponibles

El sistema debe permitir consultar disponibilidad de un medico en un rango de fechas:

- Parametros: `medicoId`, `fechaInicio`, `fechaFin`.
- Debe devolver franjas disponibles de 30 minutos.
- Las franjas ya ocupadas por citas programadas no deben aparecer.

### RF-05 - Cancelacion de citas

El sistema debe permitir cancelar una cita programada:

- Recibe el ID de la cita.
- Cambia el estado a `CANCELADA`.
- Registra fecha y hora de cancelacion.
- Aplica regla de penalizacion por cancelacion tardia.

### RF-06 - Listado de citas

El sistema debe permitir listar citas con filtros opcionales:

- `medicoId`.
- `pacienteId`.
- `estado`: `PROGRAMADA`, `CANCELADA`, `ATENDIDA`.
- Rango de fechas: `fechaInicio`, `fechaFin`.

### Reprogramacion

Aunque aparece como regla de negocio, debe implementarse como caso de uso explicito:

- Cancelar la cita anterior aplicando penalizacion si corresponde.
- Crear una nueva cita con el nuevo horario.
- Validar disponibilidad del medico.
- Validar conflictos del paciente.

---

## Reglas de negocio obligatorias

### RN-01 - Franjas horarias de atencion

- Lunes a viernes: 08:00 a 18:00.
- Sabados: 08:00 a 13:00.
- Domingos y festivos: no hay atencion.
- Las citas solo pueden programarse en franjas de 30 minutos.
- No se aceptan horarios fuera de las franjas exactas.

### RN-02 - No duplicidad de citas por medico

Un medico no puede tener dos citas en la misma franja horaria de 30 minutos. Si el horario ya esta ocupado por una cita programada, el sistema debe responder con error claro, preferiblemente HTTP `409 Conflict`.

### RN-03 - Antiguedad minima del paciente

No se aceptan fechas de nacimiento futuras. Si no se proporciona fecha de nacimiento al agendar, se asume edad 0.

### RN-04 - Conflicto de paciente

Un paciente no puede tener dos citas en la misma franja horaria. La validacion debe evitar conflictos de agenda del paciente aunque intente reservar con otro medico.

> Nota: el enunciado menciona conflicto con el mismo medico, pero tambien indica que no debe permitirse aunque sea otro medico en otra especialidad. Para evitar ambiguedad, implementar la regla mas estricta: un paciente no puede tener dos citas programadas en la misma franja, sin importar el medico.

### RN-05 - Penalizacion por cancelacion tardia

- Si una cita se cancela con menos de 2 horas de antelacion, se registra una penalizacion.
- Un paciente con 3 o mas penalizaciones en los ultimos 30 dias no puede agendar nuevas citas.
- La restriccion se mantiene hasta que transcurran los 30 dias desde las penalizaciones aplicables.

### RN-06 - Reprogramacion

La reprogramacion debe tratarse como una operacion compuesta:

1. Cancelar cita anterior.
2. Aplicar penalizacion si corresponde.
3. Crear nueva cita.
4. Validar reglas de disponibilidad, paciente y medico.

---

## Arquitectura solicitada

Usar arquitectura limpia / hexagonal para separar dominio, casos de uso, infraestructura y adaptadores.

Estructura sugerida:

```text
src/main/java/com/ceiba/agendamiento
├── domain
│   ├── model
│   ├── policy
│   ├── exception
│   └── port
├── application
│   ├── usecase
│   └── service
├── infrastructure
│   ├── persistence
│   ├── dynamodb
│   ├── config
│   └── seed
└── api
    ├── controller
    ├── dto
    ├── mapper
    └── error
```

### Principios obligatorios

- El dominio no debe depender de Spring, AWS, DynamoDB ni frameworks externos.
- Los casos de uso deben estar desacoplados de la persistencia.
- Las validaciones de negocio deben estar en dominio o application service, no solo en controladores.
- Las respuestas HTTP deben ser consistentes y documentadas.
- Evitar logica de negocio dentro de controladores.
- Evitar exponer entidades de persistencia como DTOs de API.

---

## Tecnologia base

### Backend

- Java 17 o Java 21.
- Spring Boot 3.x.
- Maven.
- Spring Web.
- Bean Validation.
- Lombok opcional, pero no obligatorio.
- MapStruct opcional para mapeo DTO-dominio.
- springdoc-openapi para Swagger/OpenAPI.

### Persistencia

Para ejecucion local y despliegue serverless en AWS, usar preferiblemente:

- DynamoDB como persistencia cloud serverless.
- DynamoDB Local o LocalStack para desarrollo y pruebas de integracion.

Justificacion:

- Encaja con infraestructura serverless.
- Evita mantener una base de datos relacional encendida.
- Es compatible con AWS Free Tier / bajo costo si se usa bajo demanda y con poco trafico.
- Simplifica despliegue del MVP sin RDS.

### Infraestructura

Usar infraestructura como codigo. Se recomienda AWS SAM por simplicidad para Lambda + API Gateway + DynamoDB.

Recursos esperados:

- AWS Lambda para backend Java.
- Amazon API Gateway HTTP API.
- DynamoDB tables.
- CloudWatch Logs con retencion limitada.
- IAM roles con permisos minimos.

No usar recursos que puedan generar costos innecesarios:

- No NAT Gateway.
- No Load Balancer.
- No RDS.
- No ECS Fargate para este MVP.
- No Elastic IP.

---

## Estrategia serverless AWS Free Tier

### Arquitectura cloud objetivo

```text
Cliente HTTP / Postman / Swagger
        ↓
API Gateway HTTP API
        ↓
AWS Lambda Java Spring Boot
        ↓
DynamoDB
```

### IaC requerida

Crear carpeta:

```text
infrastructure/
└── sam/
    └── template.yaml
```

El template debe definir:

- Funcion Lambda.
- API Gateway HTTP API.
- Tabla `Doctors`.
- Tabla `Patients`.
- Tabla `Appointments`.
- Tabla `Penalties`.
- Variables de entorno para nombres de tablas.
- Politicas IAM minimas para acceso a DynamoDB.
- Retencion limitada de logs.

### Consideraciones de costo

- Usar DynamoDB `PAY_PER_REQUEST`.
- Configurar memoria Lambda razonable para Java, por ejemplo 1024 MB, ajustable.
- Configurar timeout controlado, por ejemplo 20 o 30 segundos.
- Definir retencion de logs de 7 dias.
- Crear AWS Budget manual recomendado de 1 USD.

---

## Endpoints minimos esperados

### Medicos

```http
POST /api/doctors
GET /api/doctors
GET /api/doctors/{id}
```

### Pacientes

```http
POST /api/patients
GET /api/patients/{id}
GET /api/patients/by-document/{document}
```

### Citas

```http
POST /api/appointments
GET /api/appointments
GET /api/appointments/{id}
PATCH /api/appointments/{id}/cancel
POST /api/appointments/{id}/reschedule
GET /api/doctors/{doctorId}/availability?startDate=YYYY-MM-DD&endDate=YYYY-MM-DD
```

---

## Estados de cita

Usar enum:

```text
PROGRAMADA
CANCELADA
ATENDIDA
```

---

## Manejo de errores

Implementar `@ControllerAdvice` para respuestas consistentes.

Codigos esperados:

- `200 OK` para consultas exitosas.
- `201 Created` para creaciones exitosas.
- `400 Bad Request` para validaciones de entrada.
- `404 Not Found` para medico, paciente o cita inexistente.
- `409 Conflict` para conflictos de horario, duplicidad o bloqueo por penalizaciones.
- `500 Internal Server Error` para errores no controlados.

Formato sugerido:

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

---

## Pruebas automatizadas obligatorias

El enunciado exige pruebas automatizadas como minimo unitarias. Para este proyecto se debe ir mas alla e incluir una estrategia completa de pruebas automatizadas.

### 1. Pruebas unitarias

Objetivo: validar reglas de negocio puras sin Spring ni AWS.

Cubrir:

- Generacion de franjas horarias laborales.
- Rechazo de domingos y festivos.
- Rechazo de horarios fuera de jornada.
- Rechazo de horarios que no caen en bloques de 30 minutos.
- Validacion de cita duplicada por medico.
- Validacion de conflicto de paciente.
- Penalizacion por cancelacion tardia.
- Bloqueo por 3 penalizaciones en 30 dias.
- Reprogramacion.

Herramientas:

- JUnit 5.
- AssertJ.
- Mockito.

### 2. Pruebas de integracion

Objetivo: validar adapters, persistencia y casos de uso reales.

Cubrir:

- Crear medico y consultarlo.
- Crear paciente y validar documento unico.
- Crear cita con medico y paciente existentes.
- Intentar crear cita en franja ocupada.
- Cancelar cita y registrar penalizacion si aplica.
- Consultar disponibilidad excluyendo franjas ocupadas.

Herramientas sugeridas:

- Spring Boot Test.
- Testcontainers con DynamoDB Local o LocalStack.
- Perfil `test`.

### 3. Pruebas de API / contrato HTTP

Objetivo: validar comportamiento HTTP real de la API.

Cubrir:

- Codigos HTTP esperados.
- Formato de errores.
- Validaciones de payload.
- Ejemplos de request/response.

Herramientas sugeridas:

- MockMvc o RestAssured.
- OpenAPI validation opcional.

### 4. Pruebas end-to-end automatizadas del backend

Objetivo: validar flujos funcionales completos sin frontend.

Flujos minimos:

- Registrar paciente → consultar disponibilidad → crear cita → listar citas.
- Crear cita → cancelar tarde → registrar penalizacion.
- Registrar 3 penalizaciones → intentar agendar → recibir 409.
- Crear cita → reprogramar → verificar cita anterior cancelada y nueva cita programada.

Estas pruebas deben correr de forma automatica en CI.

### 5. Pruebas de arquitectura

Objetivo: garantizar separacion de responsabilidades.

Herramienta sugerida:

- ArchUnit.

Reglas sugeridas:

- `domain` no depende de `infrastructure`.
- `domain` no depende de Spring.
- `api` no accede directamente a repositorios de infraestructura.
- Los controladores solo llaman casos de uso o servicios de aplicacion.

---

## CI/CD

Configurar GitHub Actions en repositorio publico.

Workflow minimo:

```text
.github/workflows/ci.yml
```

Debe ejecutar:

- Checkout.
- Setup Java.
- Build.
- Unit tests.
- Integration tests.
- API tests.
- ArchUnit tests.
- Verificacion de cobertura.

Comando sugerido:

```bash
mvn clean verify
```

### Cobertura minima sugerida

- Line coverage minima: 80%.
- Branch coverage deseable en reglas de negocio criticas.
- Priorizar cobertura de dominio y casos de uso sobre controladores simples.

---

## Documentacion obligatoria

El repositorio debe incluir:

### README.md

Debe contener:

- Descripcion del problema.
- Arquitectura elegida y justificacion.
- Tecnologias utilizadas.
- Como ejecutar localmente.
- Como ejecutar pruebas.
- Como desplegar en AWS con IaC.
- Endpoints con ejemplos request/response.
- Variables de entorno.
- Consideraciones de costos Free Tier.

### docs/

Crear carpeta:

```text
docs/
├── architecture.md
├── api-examples.md
├── testing-strategy.md
└── deployment-aws.md
```

### OpenAPI

Habilitar Swagger UI local:

```text
/swagger-ui.html
```

---

## Seguridad

Aunque no se requiere autenticacion/autorizacion, se debe contemplar seguridad basica:

- Validar entradas con Bean Validation.
- No exponer stack traces al cliente.
- No registrar datos sensibles innecesarios.
- Usar mensajes de error claros pero controlados.
- No subir secretos al repositorio.
- Incluir `.env.example` y `.gitignore`.
- IAM con minimo privilegio en AWS.

---

## Convenciones de codigo

- Usar nombres de clases y metodos claros.
- Mantener metodos pequenos y cohesionados.
- Aplicar SOLID.
- Evitar duplicacion de reglas de negocio.
- Usar excepciones de dominio para errores esperados.
- Mantener DTOs separados de modelos de dominio.
- Usar reloj inyectable (`Clock`) para pruebas de tiempo.
- Evitar `LocalDateTime.now()` directo en reglas criticas.

---

## Modelo de dominio sugerido

### Doctor

```text
id
fullName
specialty
phone
email
```

### Patient

```text
id
fullName
identityDocument
phone
email
birthDate
```

### Appointment

```text
id
patientId
doctorId
scheduledAt
status
cancelledAt
createdAt
updatedAt
```

### Penalty

```text
id
patientId
appointmentId
createdAt
reason
```

---

## Decisiones tecnicas iniciales

### Por que Spring Boot 3.x

Es la tecnologia solicitada por el enunciado y permite construir una API REST robusta, con validacion, manejo de errores, pruebas automatizadas y documentacion OpenAPI de forma estandar.

### Por que arquitectura hexagonal

Permite mantener el dominio independiente de frameworks y de AWS. Esto facilita probar reglas de negocio sin infraestructura, cambiar persistencia si fuera necesario y demostrar separacion de responsabilidades.

### Por que DynamoDB

DynamoDB encaja con el objetivo serverless y evita provisionar una base de datos relacional permanente. Para el MVP, los accesos son simples: medicos, pacientes, citas por medico/paciente/fecha y penalizaciones por paciente.

### Por que AWS SAM

SAM simplifica el despliegue serverless de API Gateway, Lambda y DynamoDB. Es adecuado para una prueba tecnica porque permite describir la infraestructura como codigo sin introducir complejidad excesiva.

### Por que pruebas mas alla de unitarias

El dominio depende fuertemente de reglas de tiempo, disponibilidad y conflictos. Las pruebas unitarias validan reglas puras, pero las pruebas de integracion y API aseguran que persistencia, endpoints, errores y flujos completos funcionen correctamente.

---

## Reglas para desarrollo con IA / SDD

1. Antes de codificar, generar o mantener documentos de especificacion:
   - `requirements.md`
   - `design.md`
   - `tasks.md`

2. Cada tarea debe mapearse a un requerimiento funcional o regla de negocio.

3. No implementar features fuera del alcance sin documentarlas.

4. Las pruebas deben escribirse junto con la implementacion del caso de uso.

5. Cada regla de negocio critica debe tener pruebas unitarias y al menos una prueba de flujo.

6. No introducir frontend.

7. No introducir autenticacion/autorizacion porque el enunciado no la requiere.

8. Mantener el repositorio publico libre de secretos.

9. Todo cambio relevante debe quedar documentado en README o docs.

10. El despliegue cloud debe realizarse mediante IaC, no manualmente desde consola.

---

## Entregables esperados

- Codigo fuente completo en GitHub publico `agendamiento-ceiba`.
- API REST funcional.
- README.md completo.
- Documentacion tecnica en `docs/`.
- Pruebas unitarias.
- Pruebas de integracion.
- Pruebas de API.
- Pruebas E2E backend.
- Pruebas de arquitectura.
- Workflow CI en GitHub Actions.
- Infraestructura serverless AWS mediante SAM.
- Instrucciones claras para despliegue en AWS Free Tier.

---

## Criterio de finalizacion

El proyecto se considera listo cuando:

- Cumple RF-01 a RF-06 y RN-01 a RN-06.
- Compila con `mvn clean verify`.
- Ejecuta localmente con `mvn spring-boot:run`.
- Expone Swagger/OpenAPI.
- Los flujos criticos tienen pruebas automatizadas.
- El manejo de errores es consistente.
- La documentacion permite ejecutar, probar y desplegar el proyecto.
- La infraestructura se puede desplegar con SAM en AWS.
- No existen secretos en el repositorio.
