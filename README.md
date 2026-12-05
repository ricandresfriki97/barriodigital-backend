# BarrioDigital (Caso 4) — Backend · Examen Final DSY1107

Solución de microservicios Spring Boot para trámites municipales, con mensajería **RabbitMQ** y streaming de eventos **Apache Kafka**.
Se despliega en **AWS**: Cognito (IDaaS), API Gateway (API Manager), EC2 con Docker Compose y RDS PostgreSQL.

```
Angular (Amplify) ──login──► Amazon Cognito (emite JWT)
       │ Bearer JWT
       ▼
API Gateway (valida JWT) ──► EC2 :8090 ms-barriodigital-bff (valida JWT + roles)
                                  ├─► ms-barriodigital-requests :8081 ──► RDS PostgreSQL
                                  │      ├─ productor RabbitMQ: cmd.direct / evt.topic
                                  │      └─ ÚNICO productor Kafka: tramites-eventos / tramites-auditoria
                                  ├─► ms-barriodigital-catalog  :8082 ──► RDS (NO publica en Kafka)
                                  └─► ms-barriodigital-consumer (Kafka: reportes + auditoría) ──► RDS
ms-barriodigital-notify      :8083  consumidor RabbitMQ (ACK/NACK, reintentos, DLQ) + registro de DLQ (GET /api/dlq)
ms-barriodigital-rabbitadmin :8086  administra colas, exchanges y bindings
ms-barriodigital-kafkaadmin  :8084  administra tópicos, configuraciones y consumer groups
RabbitMQ: 2 nodos en clúster (:15672 / :15673) · Kafka: 3 ZooKeeper + 3 brokers · Kafka UI :8080
```

## RabbitMQ
| Exchange | Tipo | Routing key | Cola | DLQ |
|---|---|---|---|---|
| `cmd.direct` | direct | `email.send` | `q.cmd.email` | `q.cmd.email.dlq` |
| `cmd.direct` | direct | `sms.send` | `q.cmd.sms` | `q.cmd.sms.dlq` |
| `evt.topic` | topic | `tramite.#` | `q.evt.tramite` | `q.evt.tramite.dlq` |
| `dlx.direct` | direct | `<cola>.dlq` | las 3 DLQ | — |

Error controlado: un trámite con `emailNotificacion = error@barriodigital.test` falla 3 veces y termina en `q.cmd.email.dlq`.

## Kafka
| Tópico | Particiones | Réplicas | Retención | Productor | Consumer group |
|---|---|---|---|---|---|
| `tramites-eventos` | 3 | 3 | 7 días | requests | `barriodigital-reportes` |
| `tramites-auditoria` | 3 | 3 | 30 días | requests | `barriodigital-auditoria` |

## Levantar en local
```powershell
copy .env.example .env      # cambia los CAMBIA_..., y DEMO_MODE=true si pruebas sin Cognito
docker compose --profile localdb up -d --build
```
## Desplegar en AWS Academy
Scripts en `deploy/aws/` (AWS CloudShell). Paso a paso en **GUIA-EFT.md**.

## Pruebas
Postman: `postman/BarrioDigital-EFT.postman_collection.json` (JWT válido/inválido, DLQ, administradores RabbitMQ y Kafka).
