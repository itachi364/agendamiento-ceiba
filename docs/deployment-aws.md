# Despliegue AWS SAM

La infraestructura serverless esta definida en `infrastructure/sam/template.yaml`.

## Recursos

- Amazon API Gateway HTTP API.
- AWS Lambda Java 21.
- DynamoDB `PAY_PER_REQUEST`.
- Tablas `Doctors`, `Patients`, `Appointments`, `Penalties` e `IdempotencyRecords`.
- Indices secundarios para patrones de acceso de pacientes, citas y penalizaciones.
- TTL en `IdempotencyRecords`.
- CloudWatch Logs con retencion de 7 dias.
- IAM limitado a las tablas e indices definidos.

## Validacion

```bash
sam validate --template-file infrastructure/sam/template.yaml
sam validate --lint --template-file infrastructure/sam/template.yaml
```

## Empaquetado Local

```bash
mvn clean package
```

## Despliegue Guiado

```bash
sam deploy --guided --template-file infrastructure/sam/template.yaml
```

No ejecutes despliegues contra AWS sin revisar la cuenta, region, presupuesto y nombres de stack.

## Costos

El diseno prioriza Free Tier y bajo costo:

- DynamoDB bajo demanda.
- Sin NAT Gateway.
- Sin Load Balancer.
- Sin RDS.
- Sin ECS/Fargate.
- Sin Elastic IP.

Se recomienda crear manualmente un AWS Budget de 1 USD para alertas tempranas.