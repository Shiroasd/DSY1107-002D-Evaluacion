# CloudStock Pro — Sistema de Gestión de Inventario Cloud Native

Sistema de gestión de inventario comercial con catálogo, historial de movimientos, analítica, alertas críticas y administración de mensajería. Construido con **Spring Boot 3.5.16** (compilación Java 17 / JDK 21), **Angular 17.3** (standalone + MSAL PKCE), **Microsoft Entra ID (JWT)**, **Apache Kafka** (3 brokers + 3 ZooKeeper + Kafka UI), **RabbitMQ** (clúster de 2 nodos + DLX/DLQ) y persistencia dual (**H2** local / **PostgreSQL** en despliegue).

---

## 1. Estructura del repositorio

```text
DSY1107-002D-Evaluacion/
├── README.md                                    # Documentación principal consolidada
├── AGENTS.md                                    # Instrucciones de trabajo del repositorio
├── .env.example                                 # Plantilla de variables privadas para Compose
├── Retail_Inventory_API.postman_collection.json # Colección Postman completa (Inventario, Kafka, RabbitMQ)
├── backend/                                     # Backend modular Spring Boot 3.5.16 (Java 17)
│   ├── Dockerfile
│   ├── pom.xml & mvnw / mvnw.cmd
│   └── src/
│       ├── main/java/com/retail/inventory/
│       │   ├── config/        # SecurityConfig, AzureJwtGrantedAuthoritiesConverter, CorsConfig, InventarioKafkaConfig, RabbitMQConfig, RabbitMQProperties
│       │   ├── consumer/      # Consumidores Kafka (Movimiento, Analítica, Alerta, Validator, Persistence) y RabbitMQ (Auditoria, Notificaciones, Reposicion, MessageAckHandler)
│       │   ├── controller/    # Product, Category, Movimiento, Alerta, Analitica, KafkaAdmin, RabbitAdmin, Health
│       │   ├── domain/        # Entidades JPA: Product, Category, MovimientoInventario, AlertaInventario, MetricaInventario, EventoAnaliticaProcesado
│       │   ├── dto/           # DTOs REST, eventos Kafka/AMQP y DTOs de administración
│       │   ├── exception/     # GlobalExceptionHandler, CustomAuthenticationEntryPoint, CustomAccessDeniedHandler
│       │   ├── messaging/     # ConfirmedRabbitPublisher, StockAlertConsumer, AuditLogConsumer, DeadLetterQueueConsumer
│       │   ├── repository/    # Repositorios Spring Data JPA
│       │   └── service/       # Servicios de dominio, productores Kafka, RabbitInventoryEventPublisherImpl, KafkaConsumerGroupService, RabbitAdminServiceImpl
│       ├── main/resources/    # application.yml, application-prod.yml, application-aws.yml, data.sql (10 categorías, 29 productos)
│       └── test/              # 68 pruebas (seguridad JWT/CORS, Kafka embebido/DLQ/concurrencia/recuperación, RabbitMQ aislado)
├── frontend/                                    # SPA Angular 17.3 Standalone + MSAL
│   ├── Dockerfile & nginx.conf
│   ├── package.json & tsconfig*.json
│   ├── src/app/               # components/, services/, models/, guards/, app.routes.ts, app.config.ts
│   └── tests/inventory-stream.test.cjs
├── docker/                                      # Compose RabbitMQ, Kafka/ZK/UI, despliegue 12 servicios y perfil AWS
│   ├── docker-compose.yml                       # Clúster RabbitMQ de 2 nodos (rabbit1, rabbit2)
│   ├── docker-compose.kafka.yml                 # 3 ZooKeeper + 3 Kafka + Kafka UI
│   ├── docker-compose.deploy.yml                # Stack completo con perfiles database y admin
│   ├── docker-compose.aws.yml & cloudstock-aws.sh
│   ├── deployment-kafka.override.yml
│   ├── rabbitmq.conf & rabbitmq-bootstrap.sh
├── scripts/                                     # Scripts reproducibles de administración Kafka
│   ├── kafka-admin.ps1
│   └── kafka-admin.sh
└── evidencias-ep5/                              # Evidencias técnicas verificadas de pruebas, logs, frontend y Compose
```

---

## 2. Arquitectura y mensajería

El backend opera como un **Resource Server OAuth2 Stateless modular en un proceso** (`inventory-backend-1.0.0.jar`). Al crear un producto (`CREACION`) o modificar su stock (`ENTRADA` / `SALIDA`), `ProductServiceImpl` persiste en JPA con bloqueo pesimista (`findForStockUpdate`) y emite eventos de aplicación que se publican **después del commit** (`@TransactionalEventListener`).

### Apache Kafka
- **Configuración (`application.yml`, `InventarioKafkaConfig`):** `bootstrap-servers` (`localhost:9092,localhost:9093,localhost:9094`), `acks=all`, `enable.idempotence=true`, `StringSerializer`/`JsonSerializer` (sin type headers), `ErrorHandlingDeserializer` + `JsonDeserializer`, `enable-auto-commit=false`, `ack-mode=record`, `allow.auto.create.topics=false`, `KAFKA_LISTENER_CONCURRENCY` (predeterminado `1`, configurable hasta `12`) y `KAFKA_DLQ_ENABLED` (`true`).
- **Tópicos declarados (3 particiones, RF 3, `min.insync.replicas=2`, retención 7 días / `604800000 ms`, `cleanup.policy=delete`):**
  - `inventario.movimientos` (`InventarioMovimientoEvent`): consumido independientemente por `inventario-historial-group` (`MovimientoInventario`) e `inventario-analitica-group` (`MetricaInventario` + `EventoAnaliticaProcesado`).
  - `inventario.alertas` (`InventarioAlertaEvent`): publicado cuando `stockNuevo <= umbral` (`RABBITMQ_STOCK_CRITICO_UMBRAL=3`) y consumido por `inventario-alertas-group` (`AlertaInventario`).
  - `inventario.movimientos.dlq` e `inventario.alertas.dlq`: tópicos DLQ alimentados por `DeadLetterPublishingRecoverer` ante JSON corrupto (`DeserializationException`) o eventos inválidos (`EventoInvalidoException`), sin bloquear particiones.
- **Resiliencia ante fallos de persistencia:** `InventarioKafkaPersistence` reintenta hasta 3 veces (1 s) ante errores JPA/transacción y, si persisten, `CommonContainerStoppingErrorHandler` detiene únicamente el listener afectado sin confirmar el offset pendiente. La reanudación controlada se realiza mediante `POST /api/v1/admin/kafka/listeners/{listenerId}/resume`.

### RabbitMQ
- **Topología principal (`inventario.exchange` topic + `inventario.dlx.exchange` direct):**
  - `inventario.auditoria.queue` (`inventario.#`) → DLQ `inventario.auditoria.dlq` (`dlq.auditoria`)
  - `inventario.notificaciones.queue` (`inventario.stock.modificado`) → DLQ `inventario.notificaciones.dlq` (`dlq.notificaciones`)
  - `inventario.reposicion.queue` (`reposicion.stock.critico`) → DLQ `inventario.reposicion.dlq` (`dlq.reposicion`)
- **Topología complementaria (`stockAlertTopology`):** `inventory.topic.exchange` / `inventory.dlx.exchange` con colas `stock-alert`, `audit-log` y `dead-letter` (`DeadLetterQueueConsumer` con inspección de `x-death`).
- **Confirmaciones:** `ConfirmedRabbitPublisher` usa entrega persistente, `mandatory=true`, publisher confirms correlacionados y returns. `MessageAckHandler` ejecuta `basicAck` en éxito, 1 reentrega en fallos recuperables y `basicNack(requeue=false)` hacia DLQ en payloads inválidos o reintento agotado.

---

## 3. Seguridad (Microsoft Entra ID y RBAC)

- **Backend (`SecurityConfig`, `AzureJwtGrantedAuthoritiesConverter`, `CorsConfig`):**
  - Valida firma JWKS del tenant configurado, `iss` (v1.0/v2.0), `aud` (`AZURE_CLIENT_ID` / `AZURE_APP_ID_URI`), `exp` y `nbf`.
  - `/healthz` es público; `/actuator/**` está denegado; `/h2-console/**` está deshabilitado por defecto (`H2_CONSOLE_ENABLED=false`).
  - CORS prohíbe wildcard `*` y permite solo los orígenes de `CORS_ALLOWED_ORIGINS` (por defecto `http://localhost:4200,http://127.0.0.1:4200` en local; vacío en `prod`/`aws`).
- **Frontend Angular 17 (`MsalInterceptor`, `authGuard`, `inventoryPermissions`):**
  - Autenticación OAuth2 PKCE con MSAL. El interceptor adjunta `Bearer <accessToken>` exclusivamente a `environment.apiConfig.baseUrl` y limpia la sesión ante `401`.
  - Rutas SPA: `/` (Landing), `/auth`, `/inventory`, `/categories`, `/analytics` (polling 15 s), `/movements` (polling 5 s) y `/alerts` (polling 5 s).

| Recurso | Sin token | Usuario autenticado (lector) | Scope delegado / Rol `Admin` |
|---|---|---|---|
| `GET /healthz` | `200` | `200` | `200` |
| `GET /api/v1/products`, `/categories`, `/movimientos`, `/alertas`, `/analytics/inventory/*` | `401` | `200` | `200` |
| `POST` / `PUT` / `DELETE` productos y categorías | `401` | `403` | `Admin` o `OT.Create` / `OT.Update` / `OT.Delete` |
| `/api/v1/admin/rabbitmq/**` (recursos `demo.*` + `confirm`) | `401` | `403` | `Admin` o `OT.Admin` |
| `/api/v1/admin/kafka/**` (`topics`, `consumer-groups`, `listeners`) | `401` | `403` | **Solo rol explícito `Admin`/`ADMIN`** |

---

## 4. Catálogo de endpoints REST

- **Productos y Categorías:** `GET/POST /api/v1/products`, `GET/PUT/DELETE /api/v1/products/{id}`, `GET/POST /api/v1/categories`, `GET/PUT/DELETE /api/v1/categories/{id}`.
- **Streaming Kafka (solo lectura):**
  - `GET /api/v1/movimientos?productoId=&page=0&size=20&orden=desc`
  - `GET /api/v1/products/{id}/movimientos?page=0&size=20&orden=asc`
  - `GET /api/v1/alertas?page=0&size=20`
  - `GET /api/v1/analytics/inventory/summary`, `/products`, `/top-products?limit=5`
- **Administración Kafka (`/api/v1/admin/kafka`):**
  - `GET /topics`, `GET /topics/{name}`, `POST /topics` (`demo.*`), `PATCH /topics/{name}/config`, `PATCH /topics/{name}/partitions`, `DELETE /topics/{name}?confirm={name}` (`KAFKA_ALLOW_TOPIC_DELETION=true`)
  - `GET /consumer-groups`, `GET /consumer-groups/{groupId}`
  - `GET /listeners`, `POST /listeners/{listenerId}/resume`
- **Administración RabbitMQ (`/api/v1/admin/rabbitmq`):**
  - `POST /queues`, `GET /queues/{queueName}`, `DELETE /queues/{queueName}?confirm=`, `POST /queues/{queueName}/purge?confirm=`
  - `POST /exchanges`, `DELETE /exchanges/{exchangeName}?confirm=`
  - `POST /bindings`, `DELETE /bindings?confirm={queueName}`

Colección completa lista para importar: [Retail_Inventory_API.postman_collection.json](Retail_Inventory_API.postman_collection.json).

---

## 5. Ejecución local y scripts reproducibles

### Prerrequisitos
- **JDK 21** (el proyecto compila con release Java 17)
- **Node.js 20+** y `npm`
- **Docker Desktop** con Compose v2

### Paso 1 — Configurar variables privadas e iniciar Docker Compose
```powershell
if (-not (Test-Path .env.local)) { Copy-Item .env.example .env.local }
# Completa RABBITMQ_USER, RABBITMQ_PASS, RABBITMQ_ERLANG_COOKIE y los IDs de Entra ID en .env.local

docker compose --env-file .env.local -f docker/docker-compose.yml config --quiet
docker compose --env-file .env.local -f docker/docker-compose.kafka.yml config --quiet
docker compose --env-file .env.local -f docker/docker-compose.yml up -d --wait
docker compose --env-file .env.local -f docker/docker-compose.kafka.yml up -d --wait
```
- **Kafka UI:** `http://127.0.0.1:8085`
- **RabbitMQ Management:** `http://127.0.0.1:15672`

### Paso 2 — Iniciar Backend Spring Boot
```powershell
$env:INVENTARIO_KAFKA_ENABLED = 'true'
$env:KAFKA_LISTENER_CONCURRENCY = '3'   # Opcional: 3 hilos por grupo para repartir las 3 particiones
$env:SPRING_RABBITMQ_USERNAME = '<usuario-rabbitmq>'
$env:SPRING_RABBITMQ_PASSWORD = '<password-rabbitmq>'
Set-Location backend
.\mvnw.cmd spring-boot:run
```

### Paso 3 — Iniciar Frontend Angular
```powershell
Set-Location frontend
npm.cmd ci
npm.cmd start
```
Abrir `http://localhost:4200`.

### Scripts de administración Kafka
Disponibles en [scripts/kafka-admin.ps1](scripts/kafka-admin.ps1) (PowerShell) y [scripts/kafka-admin.sh](scripts/kafka-admin.sh) (Bash):
```powershell
.\scripts\kafka-admin.ps1 cluster-info
.\scripts\kafka-admin.ps1 topics-list
.\scripts\kafka-admin.ps1 topic-describe
.\scripts\kafka-admin.ps1 topic-create -Topic demo.ep5 -Partitions 3 -ReplicationFactor 3 -RetentionMs 86400000
.\scripts\kafka-admin.ps1 topic-alter-config -Topic demo.ep5 -RetentionMs 3600000 -CleanupPolicy delete
.\scripts\kafka-admin.ps1 topic-alter-partitions -Topic demo.ep5 -Partitions 4
.\scripts\kafka-admin.ps1 group-describe -Group inventario-historial-group
.\scripts\kafka-admin.ps1 topic-offsets -Topic inventario.movimientos
.\scripts\kafka-admin.ps1 topic-delete -Topic demo.ep5 -Confirm demo.ep5
```

---

## 6. Pruebas, evidencias EP5 y estado de despliegue

### Comandos de verificación
```powershell
# Backend (EmbeddedKafka + H2 en memoria; opcional RabbitMQ aislado con CLOUDSTOCK_ISOLATED_RABBIT_TEST=true)
cd backend; .\mvnw.cmd verify

# Frontend
cd frontend; npm.cmd test; .\node_modules\.bin\tsc.cmd --project tsconfig.app.json --noEmit; npm.cmd run build
```

### Resultados verificados y carpeta de evidencias
- **Backend (`.\mvnw.cmd verify`):** **68 pruebas contabilizadas, 0 fallos, 0 errores, 1 omitida** (`InventarioMensajeriaAisladaTest`, condicionada a `CLOUDSTOCK_ISOLATED_RABBIT_TEST=true` y broker Docker aislado), `BUILD SUCCESS` y paquete `backend/target/inventory-backend-1.0.0.jar`.
- **Frontend:** `npm.cmd test` **6/6 aprobadas**, `tsc --noEmit` **0 errores**, `ng build --configuration production` **exitoso** (`603.54 kB` iniciales).
- **Docker Compose:** `config --quiet` validado (`exit 0`) para `docker-compose.yml`, `docker-compose.kafka.yml` y `docker-compose.deploy.yml`.
- **Evidencias organizadas:** [evidencias-ep5/README.md](evidencias-ep5/README.md).

### Notas de producción / AWS Academy
- El perfil `prod` / `aws` (`application-prod.yml`, `application-aws.yml`, `docker/docker-compose.aws.yml`, `docker/cloudstock-aws.sh`) configura PostgreSQL (`ddl-auto=validate`), `sslmode=verify-full` y Kafka/RabbitMQ internos.
- No incluye migraciones Flyway/Liquibase ni Outbox transaccional post-commit, y el despliegue integral en AWS Academy permanece sujeto a restricciones IAM/presupuesto y a la configuración de RDS, HTTPS confiable, CORS y URI SPA en Entra ID.
