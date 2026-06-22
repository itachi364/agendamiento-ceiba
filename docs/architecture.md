# Arquitectura

`agendamiento-ceiba` usa arquitectura hexagonal / clean architecture para aislar las reglas de negocio de Spring, HTTP y AWS.

## Capas

- `domain`: modelos, politicas de negocio, excepciones y puertos.
- `application`: casos de uso y servicios de orquestacion.
- `api`: controladores REST, DTOs, mappers y manejo de errores HTTP.
- `infrastructure`: adaptadores de persistencia, configuracion, DynamoDB, festivos y Lambda.

## Reglas

- El dominio no depende de Spring, AWS, DynamoDB ni HTTP.
- Los casos de uso dependen de puertos, no de adaptadores concretos.
- Los controladores no contienen logica de negocio.
- La persistencia se conecta mediante adaptadores intercambiables.

## Flujo Principal

```mermaid
flowchart LR
    Cliente[Cliente HTTP]
    Controller[Controlador REST]
    UseCase[Caso de uso]
    Domain[Dominio]
    Port[Puerto]
    Adapter[Adaptador]
    Dynamo[(DynamoDB)]

    Cliente --> Controller
    Controller --> UseCase
    UseCase --> Domain
    UseCase --> Port
    Port --> Adapter
    Adapter --> Dynamo
```

## Decisiones

- Java 21 por soporte LTS y compatibilidad con Spring Boot 3.x.
- DynamoDB por bajo costo operativo y ajuste natural al despliegue serverless.
- AWS SAM por simplicidad para Lambda, HTTP API, DynamoDB, IAM y logs.
- Idempotencia con `Idempotency-Key` para controlar reintentos de reserva, cancelacion y reprogramacion.