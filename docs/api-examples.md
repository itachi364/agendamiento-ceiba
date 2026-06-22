# Ejemplos De API

La API expone endpoints publicos para el MVP. Los ejemplos usan `localhost:8080`.

## Registrar Medico

```bash
curl -X POST http://localhost:8080/api/doctors \
  -H "Content-Type: application/json" \
  -d '{"fullName":"Dra. Maria Gonzalez","specialty":"Cardiologia","phone":"5551000","email":"maria@medisalud.com"}'
```

## Registrar Paciente

```bash
curl -X POST http://localhost:8080/api/patients \
  -H "Content-Type: application/json" \
  -d '{"fullName":"Ana Perez","identityDocument":"1234567","phone":"5552000","email":"ana@medisalud.com","birthDate":"1990-01-01"}'
```

## Consultar Disponibilidad

```bash
curl "http://localhost:8080/api/doctors/{doctorId}/availability?startDate=2026-06-22&endDate=2026-06-22"
```

## Reservar Cita

```bash
curl -X POST http://localhost:8080/api/appointments \
  -H "Content-Type: application/json" \
  -H "Idempotency-Key: reserva-123" \
  -d '{"patientId":"{patientId}","doctorId":"{doctorId}","scheduledAt":"2026-06-22T08:00:00"}'
```

## Cancelar Cita

```bash
curl -X PATCH http://localhost:8080/api/appointments/{appointmentId}/cancel \
  -H "Idempotency-Key: cancelacion-123"
```

## Reprogramar Cita

```bash
curl -X POST http://localhost:8080/api/appointments/{appointmentId}/reschedule \
  -H "Content-Type: application/json" \
  -H "Idempotency-Key: reprogramacion-123" \
  -d '{"newScheduledAt":"2026-06-22T09:00:00"}'
```

## Formato De Error

```json
{
  "timestamp": "2026-06-22T12:00:00Z",
  "status": 409,
  "error": "Conflict",
  "code": "DOCTOR_SLOT_CONFLICT",
  "message": "El medico ya tiene una cita programada en esta franja horaria.",
  "path": "/api/appointments"
}
```