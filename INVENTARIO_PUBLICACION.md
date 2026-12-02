# Inventario para publicación en develop

Fecha de revisión: 2 de diciembre de 2026. El índice sigue vacío. La lista contiene el conjunto exacto de candidatos del árbol actual, incluido este archivo.

| Estado | Cantidad |
|---|---:|
| Candidatos totales | 116 |
| Modificados | 60 |
| Nuevos | 56 |
| Eliminados | 0 |

## Estado Git y seguridad

- `develop` local y remoto están en `a99f199`. `main` local y remoto están en `b0dd6c1`. `git fetch` y `git ls-remote` completados. Diferencia `HEAD...origin/develop` de 0/0 commits. No se detectaron commits nuevos de compañeros en develop.
- En la primera etapa se revisaron 408 pares de ruta/blob con patrones para AWS, GitHub, JWT, claves privadas, URLs autenticadas, asignaciones y rutas sensibles. La revisión final incorporó Gitleaks portátil 8.30.1 desde el release oficial y cotejó el SHA-256 del ZIP con el publicado. El análisis del árbol prospectivo y del historial con reglas estándar devolvió cero hallazgos. Una regla complementaria específica detectó la contraseña AMQP histórica. Los IDs de inquilino y aplicación Entra son identificadores públicos.
- **Riesgo operativo residual.** La regla AMQP detectó el literal en `docker/docker-compose.yml:9`, introducido en `3db3fdae` y confirmado en `60ce254`. Persiste en los cuatro metadatos de arranque y en el Compose AWS existente. Ningún hash de cuenta activa coincidió. El código corregido queda sujeto a aceptación expresa del riesgo antes de publicar. Se preservó el historial.
- Revisar también valores de desarrollo históricos en `docker/docker-compose.yml:7` (cookie Erlang predecible, `a99f199`), `backend/src/main/resources/application-aws.yml:13` (contraseña JDBC por defecto, `a99f199`) y `backend/src/main/resources/application.yml:69` (credencial AMQP de desarrollo, `60ce254`). Cambiarlos donde sigan activos.
- `docker/docker-compose.yml` y `.env.example`: revisar la cookie obligatoria y los puertos loopback configurables. La comprobación estática confirmó RabbitMQ, Kafka y el Compose desplegable con perfiles database/admin, y rechazó una cookie ausente. Se validaron 13 exclusiones Git y la inclusión de `.env.example`. No se arrancaron contenedores.
- Se reemplazaron IDs AWS, IP operativas y rutas personales en las evidencias por ejemplos. Usar valores reales obtenidos del inventario privado. Las referencias al estado técnico siguen documentadas.

## Fuera del commit

- Exclusiones observadas: `backend/data/`, `backend/error-backend.txt`, `backend/target/`, `frontend/.angular/`, `frontend/dist/` y `frontend/node_modules/`.
- H2 locales: `backend/data/inventory-kafka.mv.db`, `backend/data/inventory-kafka.backup.mv.db` e `backend/data/inventory-kafka.pre-carga.mv.db`. Se conservaron sus SHA-256.
- Excluidos por patrón: `.env` privados, claves, `.aws/`, `.ssh/`, `.codex/`, configuraciones privadas Docker, Maven y npm, logs, artefactos y backups cifrados. Los respaldos y claves de AWS permanecen fuera del repositorio.
- `git ls-files -ci --exclude-standard` no devolvió archivos rastreados sujetos a exclusión. Si aparece uno, coordinar su retirada del índice conservando su copia local y revisar el historial.

## Commit propuesto

`feat: consolidate CloudStock Pro streaming and AWS deployment preparation`

Tras corregir el código publicable y obtener aceptación expresa del riesgo residual o completar la remediación operativa, revalidar el remoto y la lista. Añadir rutas individuales, cotejar `git diff --cached` y publicar únicamente `develop` con push normal. Si el remoto avanzó, proponer integración antes de cambiar el árbol.


## Auditoría final de AMQP y regresión

| Entorno | Resultado del cotejo sin autenticar |
|---|---|
| Repositorio y entorno local de la auditoría | El literal exacto no aparece en el árbol publicable, la plantilla ni el entorno de la sesión. El Compose local vigente exige contraseña y cookie externas. No se identificó una JVM o un contenedor backend local del proyecto en ejecución. |
| RabbitMQ local | Ambos contenedores conservan una coincidencia en RABBITMQ_DEFAULT_PASS. Las cuentas del backend de autenticación interno de ambos nodos no coincidieron. |
| RabbitMQ AWS | El Compose existente en disco y el entorno inicial de ambos contenedores coinciden. Las dos cuentas activas exportadas desde cada nodo no coinciden. Ambos usan autenticación interna. |
| Spring AWS | El archivo y entorno efectivos de la cuenta dedicada no coinciden. Spring seguía activo y con cero reinicios. |
| Respaldo cifrado AWS | El Compose respaldado contiene el literal. Los hashes del export de usuarios no coinciden. El respaldo se examinó en memoria. |
| Cookie histórica | El default sigue en el Compose antiguo de AWS. Su hash no coincide con la cookie efectiva de ninguno de los cuatro brokers. |
| Otros integrantes | Entornos sin auditar. Solicitar a cada responsable confirmación privada de que el valor no autentica y quedó retirado de sus plantillas activas. |

La coincidencia en el entorno de inicialización puede reintroducir una contraseña conocida si se inicializa un volumen o cuenta nuevos. El cotejo no verificó cuándo ni cómo cambió una contraseña. No hubo intentos de autenticación, rotación, modificación de AWS ni recreación de contenedores.

### Procedimiento de remediación propuesto

1. Confirmar con responsables qué Compose, automatizaciones, brokers, volúmenes y servicios proyectan reutilizarse. Congelar inicializaciones desde la configuración antigua. Con autorización específica, sustituir los defaults de contraseña y cookie por referencias a secretos propios y verificar estáticamente el Compose con valores ficticios.
2. Si un entorno adicional confirma una contraseña activa coincidente, preparar una identidad o credencial nueva, con alcance mínimo y distribuida fuera de Git. Respaldar configuración y definiciones en privado. Coordinar consumidores, permisos y ventana antes de aplicar el cambio. En los brokers ya auditados no se requiere cambiar contraseñas de cuentas solo por el literal histórico.
3. Para retirar el valor del metadato de contenedores existentes, acordar una intervención separada que conserve volúmenes, IDs o equivalentes según el alcance aprobado y la cookie efectiva del clúster. Verificar brokers, consumidores, publicación y lectura. No recrear contenedores desde variables históricas.
4. Si falla una transición, restaurar la configuración y topología respaldadas con una credencial segura conocida por los clientes. Mantener los volúmenes y conservar el histórico. Repetir el cotejo y la auditoría del índice solo cuando se resuelva el bloqueo.

### Regresión final

- Maven 63/63, 0 fallos, errores u omitidas. RabbitMQ aislado listo en 20,3 s, cookie rabbitmq:0400. Su contenedor y volumen se retiraron.
- Angular 6/6, TypeScript y build de producción aprobados. RabbitMQ/Kafka/AWS Compose y perfil PostgreSQL aprobados estáticamente. Se verificó el override de puertos y el rechazo de una cookie ausente.
- Las 13 pruebas REST locales permanecen como historial. Los enlaces relativos de los once documentos solicitados y git diff --check pasaron. Los 114 candidatos conservaron las rutas y estados previstos.
- Gitleaks analizó el árbol prospectivo y el historial con reportes redactados privados. El índice real sigue vacío. No se preparó ni analizó un índice de publicación porque la condición de seguridad sigue pendiente. Fase 8 parcial, sin cambios AWS.


## Remediación AMQP preparada

**A. Código.** El Compose solo RabbitMQ y el de despliegue AWS exigen usuario, contraseña y cookie desde un entorno protegido. El bootstrap compartido conserva la cookie cuando coincide, prepara propietario rabbitmq y permisos 0400 y rechaza discrepancias. La regla LF conserva el script al clonar en Windows. Los dos nuevos candidatos respecto del inventario anterior son .gitattributes y docker/rabbitmq-bootstrap.sh.

**B. Operación.** El literal sigue en RABBITMQ_DEFAULT_PASS de rabbit1 y rabbit2 en local y AWS, y en el Compose AWS anterior. Los hashes de las cuentas activas de autenticación interna no coinciden. Tampoco coincide la credencial efectiva de Spring AWS. En local se observaron 9 colas clásicas durables, sin mensajes listos, no confirmados o consumidores en la muestra. AWS conservó 9 colas, 6 consumidores, ningún mensaje en esa muestra y Spring activo con NRestarts=0. Los cuatro nodos conservaban cookies modo 0400. La cookie activa de ninguno coincide con el default histórico según la auditoría previa. Se conservaron los respaldos cifrados originales. Una restauración de ellos exige revisar y reemplazar valores de arranque expuestos antes de usar la configuración.

### Procedimiento local · pendiente de autorización

1. En el equipo y ventana aprobados, identificar el proyecto Compose real, imágenes efectivas y archivos exactos asociados por etiquetas. Los nombres de referencia observados son rabbit1/rabbit2, volúmenes docker_rabbit1-data/docker_rabbit2-data en /var/lib/rabbitmq y red docker_rabbit-net. Confirmar de nuevo IDs, usuarios, vhost, colas, exchanges, bindings, mensajes, alarmas y dueño de las colas clásicas. Coordinar o pausar productores si la ventana lo permite.
2. Exportar definiciones cifradas y guardar configuración original, imagen y metadatos de mounts. Las definiciones no respaldan mensajes. Si se necesita una copia de datos consistente, programar la copia del volumen de cada nodo detenido y verificar su integridad antes de tocar el otro. No restaurar Mnesia sobre un clúster activo sin un procedimiento ensayado.
3. En un archivo privado, configurar usuario explícito, una clave nueva de bootstrap y la **cookie efectiva existente**, sin compartirla. La clave de bootstrap no cambia la contraseña de usuarios en volúmenes poblados. Con el Compose corregido, validar la resolución en privado y comprobar hostname, nombre de contenedor, imagen, red y nombres exactos de volúmenes. Usar el mismo nombre de proyecto observado y no ejecutar down.
4. Solo tras autorización de la ventana, aplicar un nodo por vez. Comando de referencia desde la raíz, sustituyendo el env privado: docker compose -p docker --env-file RUTA_ENV_PRIVADA -f docker/docker-compose.yml up -d --no-deps --force-recreate --pull never rabbit2. Verificar que el mismo volumen quedó montado, que ambos miembros aparecen activos y que el nodo sirve AMQP. Después de comprobar publicaciones y consumo acordados, repetir para rabbit1. Pueden cambiar los IDs de contenedor. Cola clásica alojada en el nodo intervenido y sus conexiones pueden quedar brevemente indisponibles. Los puertos pasan a loopback. Antes de aplicar, confirmar que los clientes previstos admiten esa restricción.
5. Si el nodo no vuelve al clúster, detener el procedimiento y conservar el otro nodo y ambos volúmenes. Revertir la configuración/topología de ese nodo desde la copia, manteniendo el secreto de bootstrap no expuesto y la cookie ya verificada. Rearrancar el nodo con su imagen, nombre y volumen originales, sin resetear el clúster. Verificar cuentas, mensajes y consumidores.

### Propuesta AWS · sin intervención activa

Usar docker/docker-compose.yml y docker/rabbitmq-bootstrap.sh como propuesta exclusiva de RabbitMQ para el host anterior. El Compose integral AWS también incorpora el bootstrap, pero queda fuera de la recuperación del host t3.small. Preparar la pareja de archivos y el env de modo 0600 en un área protegida fuera de la ruta activa, revisar rabbitmq.conf y comparar la resolución con los mounts y labels de los nodos existentes. Conservar la misma versión e ID de imagen y los dos volúmenes. La aplicación de la propuesta requiere autorización específica para cambiar el Compose activo y recrear cada nodo. Si existen clientes ajenos al loopback, acordar su migración antes de cambiar los enlaces.

Spring anterior usa el puerto loopback del primer nodo. Recrear ese nodo puede interrumpir temporalmente AMQP incluso si el JVM permanece activo. Para conservar continuidad, dejar rabbit1 pendiente hasta disponer de failover probado o una ventana explícitamente aprobada. Revisar también el impacto de las colas clásicas al intervenir rabbit2. La validación posterior debe observar PID, NRestarts, conexión AMQP, seis consumidores, colas y ausencia de alarmas, sin exponer JWT. Rollback por nodo como en local. No se modificaron AWS, Spring ni los contenedores principales.

### Prueba aislada y decisión de publicación

El Compose corregido se probó en un proyecto temporal con dos nodos, nombres externos y puertos de loopback exclusivos. Usuario, contraseña y cookie ausentes fueron rechazados. Una cookie distinta en un volumen ficticio también fue rechazada y el archivo anterior se conservó. Se usaron secretos nuevos, se confirmó el clúster y cookie rabbitmq:0400. Se publicó con confirm a través de un nodo, se reiniciaron ambos por separado, se comprobó el mismo volumen y se recuperó el mismo mensaje persistente con ACK. Solo se retiraron los recursos temporales. La validación del Compose integral AWS es estática. Gitleaks 8.30.1 con la regla AMQP dio cero hallazgos en el árbol de 200 archivos y uno conocido en el historial. El índice real sigue vacío.

Recomendación: publicar el código corregido solo si el escaneo final no arroja secretos nuevos y el usuario acepta explícitamente que la remediación de los cuatro contenedores principales, el Compose AWS activo y los entornos de compañeros quedan pendientes. Ninguna rama ni commit se prepara antes de esa aceptación.

## Lista exacta

| Estado | Clase | Ruta |
|---|---|---|
| Nuevo | Configuración | `.env.example` |
| Nuevo | Configuración | `.gitattributes` |
| Modificado | Configuración | `.gitignore` |
| Nuevo | Documentación | `AGENTS.md` |
| Nuevo | Documentación | `ARQUITECTURA_AWS_FASE8.md` |
| Nuevo | Documentación | `ARQUITECTURA_KAFKA_EP6.md` |
| Nuevo | Documentación | `AUDITORIA_AWS_FASE8.md` |
| Nuevo | Documentación | `AUDITORIA_VULNERABILIDADES.md` |
| Nuevo | Documentación | `CONFIGURACION_PRODUCCION.md` |
| Nuevo | Documentación | `COSTOS_AWS_FASE8.md` |
| Nuevo | Documentación | `DESPLIEGUE_AWS.md` |
| Nuevo | Documentación | `DIAGNOSTICO_BLOQUEOS_FASE8.md` |
| Nuevo | Documentación | `ESTADO_ACTUAL_PROYECTO.md` |
| Nuevo | Documentación | `EVIDENCIAS_FASE4.md` |
| Nuevo | Documentación | `EVIDENCIAS_FASE6.md` |
| Nuevo | Documentación | `EVIDENCIAS_FASE6_1.md` |
| Nuevo | Documentación | `EVIDENCIAS_FASE7.md` |
| Nuevo | Documentación | `EVIDENCIAS_FASE8.md` |
| Nuevo | Documentación | `FRONTEND_STREAMING.md` |
| Nuevo | Documentación | `GUIA_CONFIGURACION_LOCAL.md` |
| Nuevo | Documentación | `GUIA_CONTINUACION_EQUIPO.md` |
| Nuevo | Documentación | `GUIA_DEMO_AWS.md` |
| Nuevo | Documentación | `GUIA_DEMO_EP6.md` |
| Nuevo | Documentación | `GUIA_GIT_COLABORATIVO.md` |
| Nuevo | Documentación | `GUIA_LIMPIEZA_AWS.md` |
| Modificado | Documentación | `GUIA_PRUEBAS_POSTMAN.md` |
| Modificado | Documentación | `IMPLEMENTACION_HISTORIAL_KAFKA.md` |
| Nuevo | Documentación | `INVENTARIO_PUBLICACION.md` |
| Nuevo | Documentación | `INVENTARIO_RECURSOS_AWS.md` |
| Nuevo | Documentación | `MIGRACION_KAFKA_RF3.md` |
| Nuevo | Documentación | `PROMPTS_CODEX_EQUIPO.md` |
| Modificado | Documentación | `README.md` |
| Nuevo | Documentación | `RESILIENCIA_MENSAJERIA.md` |
| Modificado | Configuración | `Retail_Inventory_API.postman_collection.json` |
| Nuevo | Documentación | `TAREAS_PENDIENTES.md` |
| Nuevo | Docker | `backend/.dockerignore` |
| Nuevo | Docker | `backend/Dockerfile` |
| Modificado | Configuración | `backend/pom.xml` |
| Modificado | Código fuente | `backend/src/main/java/com/retail/inventory/config/CorsConfig.java` |
| Modificado | Código fuente | `backend/src/main/java/com/retail/inventory/config/InventarioKafkaConfig.java` |
| Modificado | Código fuente | `backend/src/main/java/com/retail/inventory/config/RabbitMQConfig.java` |
| Modificado | Código fuente | `backend/src/main/java/com/retail/inventory/config/SecurityConfig.java` |
| Modificado | Código fuente | `backend/src/main/java/com/retail/inventory/consumer/AuditoriaConsumer.java` |
| Modificado | Código fuente | `backend/src/main/java/com/retail/inventory/consumer/InventarioAlertaConsumer.java` |
| Modificado | Código fuente | `backend/src/main/java/com/retail/inventory/consumer/InventarioAnaliticaConsumer.java` |
| Nuevo | Código fuente | `backend/src/main/java/com/retail/inventory/consumer/InventarioKafkaPersistence.java` |
| Modificado | Código fuente | `backend/src/main/java/com/retail/inventory/consumer/InventarioMovimientoConsumer.java` |
| Modificado | Código fuente | `backend/src/main/java/com/retail/inventory/consumer/InventarioMovimientoValidator.java` |
| Modificado | Código fuente | `backend/src/main/java/com/retail/inventory/consumer/MessageAckHandler.java` |
| Modificado | Código fuente | `backend/src/main/java/com/retail/inventory/consumer/NotificacionesConsumer.java` |
| Modificado | Código fuente | `backend/src/main/java/com/retail/inventory/consumer/ReposicionConsumer.java` |
| Nuevo | Código fuente | `backend/src/main/java/com/retail/inventory/controller/HealthController.java` |
| Modificado | Código fuente | `backend/src/main/java/com/retail/inventory/controller/KafkaAdminController.java` |
| Modificado | Código fuente | `backend/src/main/java/com/retail/inventory/controller/RabbitAdminController.java` |
| Modificado | Código fuente | `backend/src/main/java/com/retail/inventory/dto/StockModificadoEvent.java` |
| Modificado | Código fuente | `backend/src/main/java/com/retail/inventory/exception/CustomAuthenticationEntryPoint.java` |
| Modificado | Código fuente | `backend/src/main/java/com/retail/inventory/exception/GlobalExceptionHandler.java` |
| Modificado | Código fuente | `backend/src/main/java/com/retail/inventory/messaging/consumer/DeadLetterQueueConsumer.java` |
| Nuevo | Código fuente | `backend/src/main/java/com/retail/inventory/messaging/publisher/ConfirmedRabbitPublisher.java` |
| Modificado | Código fuente | `backend/src/main/java/com/retail/inventory/messaging/publisher/InventoryEventPublisher.java` |
| Nuevo | Código fuente | `backend/src/main/java/com/retail/inventory/service/KafkaConsumerGroupService.java` |
| Modificado | Código fuente | `backend/src/main/java/com/retail/inventory/service/impl/InventarioAlertaProducer.java` |
| Modificado | Código fuente | `backend/src/main/java/com/retail/inventory/service/impl/InventarioMovimientoProducer.java` |
| Modificado | Código fuente | `backend/src/main/java/com/retail/inventory/service/impl/RabbitAdminServiceImpl.java` |
| Modificado | Código fuente | `backend/src/main/java/com/retail/inventory/service/impl/RabbitInventoryEventPublisherImpl.java` |
| Modificado | Configuración | `backend/src/main/resources/application-aws.yml` |
| Nuevo | Configuración | `backend/src/main/resources/application-prod.yml` |
| Modificado | Configuración | `backend/src/main/resources/application.yml` |
| Modificado | Pruebas | `backend/src/test/java/com/retail/inventory/InventarioAlertaProducerTest.java` |
| Modificado | Pruebas | `backend/src/test/java/com/retail/inventory/InventarioKafkaIntegrationTest.java` |
| Nuevo | Pruebas | `backend/src/test/java/com/retail/inventory/InventarioKafkaRecoveryTest.java` |
| Modificado | Pruebas | `backend/src/test/java/com/retail/inventory/InventarioMensajeriaAisladaTest.java` |
| Nuevo | Pruebas | `backend/src/test/java/com/retail/inventory/config/InventarioKafkaConfigTopicsTest.java` |
| Modificado | Pruebas | `backend/src/test/java/com/retail/inventory/controller/ProductSecurityTest.java` |
| Modificado | Pruebas | `backend/src/test/java/com/retail/inventory/controller/RabbitAdminSecurityTest.java` |
| Nuevo | Pruebas | `backend/src/test/java/com/retail/inventory/messaging/ConfirmedRabbitPublisherTest.java` |
| Modificado | Pruebas | `backend/src/test/java/com/retail/inventory/messaging/InventoryEventPublisherTest.java` |
| Nuevo | Pruebas | `backend/src/test/java/com/retail/inventory/service/KafkaConsumerGroupServiceTest.java` |
| Modificado | Pruebas | `backend/src/test/java/com/retail/inventory/service/RabbitAdminServiceTest.java` |
| Modificado | Pruebas | `backend/src/test/resources/application.properties` |
| Nuevo | Docker | `docker/cloudstock-aws.sh` |
| Nuevo | Docker | `docker/deployment-kafka.override.yml` |
| Nuevo | Docker | `docker/rabbitmq-bootstrap.sh` |
| Nuevo | Docker | `docker/docker-compose.aws.yml` |
| Nuevo | Docker | `docker/docker-compose.deploy.yml` |
| Modificado | Docker | `docker/docker-compose.kafka.yml` |
| Modificado | Docker | `docker/docker-compose.yml` |
| Nuevo | Docker | `frontend/.dockerignore` |
| Nuevo | Docker | `frontend/Dockerfile` |
| Nuevo | Docker | `frontend/nginx.conf` |
| Modificado | Configuración | `frontend/package-lock.json` |
| Modificado | Configuración | `frontend/package.json` |
| Modificado | Código fuente | `frontend/src/app/app.config.ts` |
| Modificado | Código fuente | `frontend/src/app/app.routes.ts` |
| Modificado | Código fuente | `frontend/src/app/components/categories/categories.component.css` |
| Modificado | Código fuente | `frontend/src/app/components/categories/categories.component.html` |
| Modificado | Código fuente | `frontend/src/app/components/categories/categories.component.ts` |
| Modificado | Código fuente | `frontend/src/app/components/inventory-analytics/inventory-analytics.component.html` |
| Modificado | Código fuente | `frontend/src/app/components/inventory-analytics/inventory-analytics.component.ts` |
| Nuevo | Código fuente | `frontend/src/app/components/inventory-events/inventory-events.component.css` |
| Nuevo | Código fuente | `frontend/src/app/components/inventory-events/inventory-events.component.html` |
| Nuevo | Código fuente | `frontend/src/app/components/inventory-events/inventory-events.component.ts` |
| Modificado | Código fuente | `frontend/src/app/components/inventory/inventory.component.css` |
| Modificado | Código fuente | `frontend/src/app/components/inventory/inventory.component.html` |
| Modificado | Código fuente | `frontend/src/app/components/inventory/inventory.component.ts` |
| Modificado | Código fuente | `frontend/src/app/components/navbar/navbar.component.css` |
| Modificado | Código fuente | `frontend/src/app/components/navbar/navbar.component.html` |
| Nuevo | Código fuente | `frontend/src/app/models/inventory-stream.model.ts` |
| Modificado | Código fuente | `frontend/src/app/services/auth.service.ts` |
| Nuevo | Código fuente | `frontend/src/app/services/inventory-permissions.ts` |
| Nuevo | Código fuente | `frontend/src/app/services/inventory-refresh.ts` |
| Modificado | Código fuente | `frontend/src/app/services/inventory.service.ts` |
| Modificado | Configuración | `frontend/src/environments/environment.development.ts` |
| Modificado | Configuración | `frontend/src/environments/environment.prod.ts` |
| Modificado | Configuración | `frontend/src/environments/environment.ts` |
| Nuevo | Pruebas | `frontend/tests/inventory-stream.test.cjs` |
