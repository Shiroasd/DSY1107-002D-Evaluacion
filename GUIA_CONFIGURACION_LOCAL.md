# Configuración local

## Herramientas

- Git y Docker Desktop con Compose v2 que soporte `include`, `!reset` y `!override`. Comprueba `git --version`, `docker version` y `docker compose version`.
- Backend compilado para Java 17. Usa JDK 21 para reproducir las pruebas y Dockerfile validados. Ejecuta Maven Wrapper con `backend/mvnw.cmd` en Windows.
- Node 20.19.5 fue validado con Angular 17.3 y npm. Angular 17 y Node 20 son una base de compatibilidad de este proyecto. Planificar la actualización antes de producción. Usa `npm ci` y los binarios de proyecto.
- Codex CLI con tu propia cuenta. Valida `codex --version` y arráncalo en la raíz. [Codex CLI](https://developers.openai.com/codex/cli)
- Postman opcional. Importa la colección y usa un entorno privado. Revisa [pruebas Postman](GUIA_PRUEBAS_POSTMAN.md).

## Configuración privada y arranque

Desde la raíz. Antes de iniciar, comprueba `docker ps --format '{{.Names}} {{.Ports}}'`. Identifica servicios existentes y colisiones. Los Compose locales usan nombres, redes y volúmenes de referencia. En un equipo que ya tiene ese stack, reutiliza solo los servicios de tu proyecto y su configuración vigente. Los puertos publicados pueden ajustarse en el archivo privado. Para un stack de pruebas adicional, usa recursos propios con nombres y puertos exclusivos.

```powershell
if (-not (Test-Path .env.local)) { Copy-Item .env.example .env.local }
notepad .env.local
docker compose --env-file .env.local -f docker/docker-compose.yml config --quiet
docker compose --env-file .env.local -f docker/docker-compose.kafka.yml config --quiet
docker compose --env-file .env.local -f docker/docker-compose.yml up -d
docker compose --env-file .env.local -f docker/docker-compose.kafka.yml up -d
```

En una instalación nueva completa `RABBITMQ_PASS` y `RABBITMQ_ERLANG_COOKIE` con valores aleatorios distintos, obtenidos de un gestor de contraseñas. Mantén la cookie existente al reutilizar volúmenes. Las credenciales de arranque de RabbitMQ no rotan usuarios ya persistidos. Las variables `KAFKA_PORT_1` a `KAFKA_PORT_3`, `KAFKA_UI_PORT` y puertos RabbitMQ tienen valores por defecto en la plantilla. Si cambias puertos, alinea Spring y tus comprobaciones.

Los Compose exigen un usuario explícito. El bootstrap protege la cookie con propietario rabbitmq y modo 0400. Si el valor suministrado difiere del que ya existe en el volumen, el arranque se detiene y conserva la cookie anterior. Para retirar metadatos antiguos de nodos principales, consulta el procedimiento de mantenimiento aprobado en [el inventario de publicación](INVENTARIO_PUBLICACION.md).

### Backend y Angular

En una consola PowerShell, desde la raíz:

```powershell
$rabbit = Get-Credential -Message "Credencial RabbitMQ local"
$env:SPRING_RABBITMQ_USERNAME = $rabbit.UserName
$env:SPRING_RABBITMQ_PASSWORD = $rabbit.GetNetworkCredential().Password
Push-Location backend
try { .\mvnw.cmd spring-boot:run } finally {
    Pop-Location
    Remove-Item Env:SPRING_RABBITMQ_PASSWORD -ErrorAction SilentlyContinue
}
```

Para puertos alternativos configura `SPRING_RABBITMQ_PORT`, `KAFKA_BOOTSTRAP_SERVERS` o `PORT` antes de arrancar Spring. El perfil local usa H2 en memoria por defecto. En otra consola:

```powershell
Set-Location frontend
npm ci
npm start
```

El navegador usa `http://localhost:4200` y el entorno de desarrollo apunta a `http://localhost:8080/api/v1`. Mantén el origen exacto en CORS y en la URI SPA de Entra. Los identificadores Entra del código son públicos y apuntan al registro académico. Si tu equipo usa otro registro autorizado, ajusta sus entornos Angular coherentemente (authority, clientId, app ID y scope) y exporta `AZURE_TENANT_ID`, `AZURE_CLIENT_ID` y `AZURE_APP_ID_URI` para Spring. Nunca agregues un client secret a Angular. Usa Postman con OAuth o un entorno privado temporal y expira o retira el JWT después. Los tokens reales permanecen fuera de exportaciones, logs y Git.

### PostgreSQL y perfil desplegable

En un ensayo propio, el Compose `docker/docker-compose.deploy.yml` admite `--profile database` para PostgreSQL interno y `--profile admin` para Kafka UI. Completa usuario y contraseña PostgreSQL, credenciales RabbitMQ e IDs Entra. La URL de ejemplo es el DNS interno del perfil database. Para ejecución host usa un endpoint PostgreSQL autorizado y selecciona el perfil adecuado. Construye las imágenes antes de `up`, desde la raíz:

```powershell
docker build -t cloudstock-backend:phase6.1 backend
docker build -t cloudstock-frontend:phase6.1 frontend
docker compose --env-file .env.local -f docker/docker-compose.deploy.yml --profile database --profile admin config --quiet
```

El perfil prod usa `ddl-auto=validate`. Prepara el esquema revisado antes de iniciar. Usa inicialización temporal solo en bases nuevas, aisladas y aprobadas. AWS usa `verify-full`, una CA de RDS y el validador `docker/cloudstock-aws.sh validate /ruta/archivo.env`. [Configuración y persistencia](CONFIGURACION_PRODUCCION.md)

### Salud y detención

```powershell
docker compose --env-file .env.local -f docker/docker-compose.kafka.yml ps
docker exec rabbit1 rabbitmq-diagnostics -q ping
curl.exe -fsS http://127.0.0.1:8080/healthz
curl.exe -sS -o NUL -w "%{http_code}" http://127.0.0.1:8080/api/v1/products
```

El endpoint protegido debe devolver 401 sin token. Kafka UI queda normalmente en `http://127.0.0.1:8085`, RabbitMQ Management en `http://127.0.0.1:15672`. Detén frontend y backend con Ctrl+C en sus consolas. Para un stack propio, usa `docker compose ... stop` sobre el mismo archivo, proyecto y env. Conserva los volúmenes. Ante puerto ocupado verifica qué proceso lo posee y coordina un puerto alternativo. Ante fallo RabbitMQ verifica cookie, credenciales y volumen. Para JWT comprueba issuer, audience, scope, expiración y rol mediante diagnósticos redactados.

## Pruebas

```powershell
Push-Location backend
.\mvnw.cmd test
Pop-Location
Push-Location frontend
npm test
npx tsc --noEmit -p tsconfig.app.json
npx ng build --configuration development
npm run build
Pop-Location
```

Para reproducir las 63 pruebas, habilita el caso RabbitMQ condicional con `CLOUDSTOCK_ISOLATED_RABBIT_TEST=true` y las cuatro variables `CLOUDSTOCK_TEST_RABBIT_PORT`, `CLOUDSTOCK_TEST_RABBIT_USER`, `CLOUDSTOCK_TEST_RABBIT_VHOST` y `CLOUDSTOCK_TEST_RABBIT_PASSWORD`. El puerto debe ser de loopback, entre 49152 y 65535. Usuario y vhost deben coincidir y comenzar con cloudstock-test-. Usa un broker exclusivo con volumen propio. Verifica cookie de Erlang con dueño rabbitmq y modo 0400 y health check antes de Maven. Retira solo los recursos de esa prueba. La suite general puede omitir ese caso sin la infraestructura aislada.
