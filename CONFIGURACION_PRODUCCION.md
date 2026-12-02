# Preparación de producción y AWS

## Perfiles y secretos

| Perfil | Base y esquema | Consola H2 | Orígenes CORS |
|---|---|---|---|
| Local sin perfil | H2 y datos iniciales según las variables locales existentes | Deshabilitada por defecto. Activación local explícita vía `H2_CONSOLE_ENABLED=true` | localhost y 127.0.0.1 en el puerto 4200 |
| Pruebas Maven | H2 en memoria, Kafka embebido y RabbitMQ aislado cuando se habilita la prueba real | Deshabilitada | Explícitos en las pruebas de CORS |
| `prod` o `aws` | PostgreSQL, validación de esquema y sin data.sql | Autoconfiguración excluida | Lista exacta, vacía por defecto |

El perfil AWS importa la configuración de producción. Suministra URL JDBC, usuario y contraseña de PostgreSQL, direcciones, usuario y contraseña RabbitMQ, brokers Kafka, tenant, client ID y App ID URI de Entra. Usa `CORS_ALLOWED_ORIGINS` separado por comas si el navegador accede al API desde otro origen. Usa `sslmode=verify-full` y CA confiable en la configuración JDBC de RDS. Mantén separado el rol con permisos de migración del rol de ejecución. Para Compose local, usa [.env.example](.env.example) y coloca el archivo real fuera del control de versiones. Los valores efectivos que Docker recibe como entorno son visibles para operadores con control del daemon. Evita guardar salidas de `docker compose config` con valores interpolados.

La SPA de producción solicita `/api/v1` al mismo origen. Nginx resuelve `backend:8080` en la red web y conserva método, ruta y consulta. MSAL redirige a la raíz del origen del navegador, que debe figurar en la aplicación SPA registrada en Entra. El tenant, client ID y scopes son metadatos públicos. Conservamos la sesión MSAL existente, incluida la caché en localStorage. Almacenar tokens en localStorage amplía el impacto de XSS. Evaluar sessionStorage y una CSP validada con redirecciones y renovación silenciosa. No incorporar secretos en la SPA.

Spring valida firma con JWKS del tenant, issuer v1/v2, audiencia del API y ventana temporal. Los errores genéricos usan mensajes sin detalles internos. La autenticación y autorización de inventario y mensajería permanecen en Spring. Kafka Admin exige el rol Admin explícito. Rabbit Admin también admite la delegación OT.Admin y conserva los controles sobre recursos de negocio. `GET /healthz` informa la vivacidad HTTP y omite detalles de dependencias. Nginx tiene su propia sonda `/healthz`. Actuator no se usa como interfaz pública.

## Empaquetado local

```powershell
docker build -t cloudstock-backend:phase6 ./backend
docker build -t cloudstock-frontend:phase6 ./frontend
docker compose --env-file <archivo-local-protegido> -p cloudstock-deploy -f docker/docker-compose.deploy.yml --profile database config --quiet
```

Maven 3.9.8 con JDK 21 compila con release 17. La prueba de regresión Maven se ejecuta aparte con Kafka embebido, H2 en memoria y RabbitMQ temporal, antes de aceptar la imagen. El frontend usa npm ci, el lockfile y npm test en la etapa Node 20. Node 20 es compatible con Angular 17.3, pero ya está fuera de su ciclo de soporte. La etapa final de Nginx no incluye Node ni node_modules. La actualización coordinada de Angular, Node y dependencias queda pendiente. [Matriz Angular y Node](https://angular.dev/reference/versions).

El Compose reutiliza la topología Kafka RF 3 de Fase 4. Despliega con nombre de proyecto propio, volúmenes propios, tres brokers, tres ZooKeeper y dos RabbitMQ. Kafka, ZooKeeper, PostgreSQL y RabbitMQ carecen de puertos publicados. Las redes de web, datos y Kafka limitan los enlaces entre servicios. Frontend y Kafka UI publican solo en loopback. Kafka UI es optativo con `--profile admin`, en modo de lectura. Restringir el acceso a operadores mediante SSH o una capa administrativa autenticada. Las comunicaciones internas del Compose académico usan protocolos sin TLS y requieren redes privadas. Dos nodos RabbitMQ con colas clásicas y varios contenedores sobre un único EC2 comparten dominios de fallo.

Para PostgreSQL incluido, habilita `--profile database`. Para PostgreSQL externo, omite ese perfil y configura URL, usuario y contraseña de esa instancia. Aplica el esquema aprobado previamente al entorno persistente. Usa scripts SQL versionados y revisados con copia de seguridad, versionado de esquema y comprobación reproducible en una base nueva. Adoptar Flyway o Liquibase cuando se aprueben las primeras migraciones y su estrategia de línea base. Solo para una base temporal vacía se puede habilitar temporalmente `SPRING_JPA_HIBERNATE_DDL_AUTO=update` y, después de crear el esquema, volver a `validate`. Los datos H2 no se migran aquí. La publicación Kafka posterior al commit mantiene una ventana de pérdida de eventos. La decisión posterior debe incluir reconciliación y un outbox transaccional con idempotencia.

## Diseño AWS Academy

Para un primer ensayo, dimensiona EC2 considerando cerca de 6 GiB de límites de contenedores del Compose y deja memoria para el sistema, Docker y picos de carga. Empieza por evaluar 8 GiB como mínimo de laboratorio y 16 GiB si se compila en el host o se prevén cargas simultáneas. Usa EBS cifrado y espacio basado en retención, tráfico y las tres réplicas. Evalúa RDS PostgreSQL privado con un Security Group separado. Verifica disponibilidad y permisos para VPC, subredes, EC2, volúmenes, ECR, roles, RDS, API Gateway, balanceadores, certificados, DNS y Secrets Manager o SSM antes de elegir los servicios. ECR es una opción para publicación autorizada en una fase posterior. Los permisos y cuotas de Academy siguen por confirmar.

Para conservar el mismo origen, enruta `/api/v1` desde un ingreso HTTPS común hacia el gateway y el resto a Nginx. Alternativamente, el frontend puede consumir un origen API separado con CORS exacto y configuración de URL e interceptor revisada. Con HTTP API Gateway, define rutas `ANY /api/v1/{proxy+}`, conserva Authorization y el path de backend, y controla el prefijo de stage con una asignación a `$request.path` si corresponde. Una integración privada requiere VPC Link y un destino compatible, por ejemplo un listener de ALB/NLB. Si Academy restringe VPC Link o balanceadores, evalúa integración HTTP con un origen público HTTPS y restringido y conserva JWT en Spring también al acceder al origen. Evita confiar en una IP privada como destino de una integración pública. [Integraciones privadas de HTTP API](https://docs.aws.amazon.com/apigateway/latest/developerguide/http-api-develop-integrations-private.html).

El backend sigue como autoridad de permisos de aplicación. Un authorizer JWT adicional de Gateway es opcional y exige comprobar issuer, audiencia y las versiones v1/v2 admitidas. Los scopes del gateway no sustituyen el rol Admin exigido por Kafka Admin. [Autorizadores JWT de HTTP API](https://docs.aws.amazon.com/apigateway/latest/developerguide/http-api-jwt-authorizer.html).

CloudStock Pro empaqueta un backend modular. Si la pauta exige despliegues separados, evaluar extraer un procesador de eventos o administración a un servicio independiente. Esto requiere contratos, identidad, propiedad de datos, observabilidad y pruebas entre servicios. Confirmar la pauta antes de asumir ese costo.


### Fase 6.1

Consulta [la auditoría de vulnerabilidades](AUDITORIA_VULNERABILIDADES.md) y [la evidencia de Fase 6.1](EVIDENCIAS_FASE6_1.md). Las etiquetas `phase6.1` son candidatas locales. La publicación sigue sujeta al control de seguridad.
