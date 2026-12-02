# Resiliencia de mensajería

## Kafka

Movimiento y alerta se validan antes de publicar y al consumir. Se mantienen las restricciones originales de cada DTO, los campos opcionales, la clave por ID de producto y el significado de cada tipo de movimiento. La validación verifica coherencia aritmética y de tipo en movimientos, y stock actual frente al umbral en alertas.

Los productores conservan `AFTER_COMMIT`, `acks=all` e idempotencia de Kafka. El cliente reintenta dentro del plazo de entrega de 15 s. El timeout de solicitud es 5 s y el bloqueo de envío se acota a 2 s. Los logs distinguen fallo síncrono de fallo en el callback, con tópico y UUID cuando existe. Un rollback no publica. Un fallo después del commit todavía puede dejar el cambio de stock sin evento y las publicaciones de ambos tópicos pueden tener resultados distintos.

En la topología EP6, los tópicos de negocio usan RF 3 y `min.insync.replicas=2`. Una escritura con `acks=all` puede completarse con dos réplicas sincronizadas y se rechaza si quedan menos. La recuperación de un broker se confirma al volver a tres miembros del ISR por partición. Los contenedores comparten un host físico. [Arquitectura Kafka EP6](ARQUITECTURA_KAFKA_EP6.md)

| Resultado de consumo | Acción |
|---|---|
| Persistencia correcta o UUID ya aplicado | Se retorna tras la transacción. `ACK RECORD` confirma el offset. |
| JSON no deserializable o evento que incumple el contrato | Se registra tópico, partición, offset y UUID cuando está disponible. El registro se descarta sin reintento ni copia, y el consumo continúa. |
| Excepción de acceso a datos, JPA o transacción | Hasta tres intentos totales con 1 s de espera. Si se agotan, se detiene el listener afectado y el registro fallido queda sin confirmar. |
| Otro fallo de procesamiento inesperado | Se detiene el listener afectado sin confirmar el registro fallido. |

Los UUID se usan para detectar reentregas en historial y alertas. Analítica persiste el UUID procesado junto con las métricas en la misma transacción. La entrega sigue siendo al menos una vez para registros reintentables que Kafka conserva. [Manejo de errores de Spring Kafka](https://docs.spring.io/spring-kafka/reference/kafka/annotation-error-handling.html)

### Recuperación

1. Identifica el listener detenido (`inventario-historial`, `inventario-alertas` o `inventario-analitica`) y registra tópico, partición, offset, UUID y error. Consulta estado del grupo y límites del log en la API de Fase 2. Una lista de miembros vacía y el aumento de lag ayudan a detectar la interrupción.
2. Corrige la causa y comprueba que el offset aún está en el rango disponible. Si el registro expiró, preserva la evidencia y evalúa un respaldo o reconciliación. Evita restablecer offsets como parte de la recuperación rutinaria.
3. Reanuda el listener gestionado por la aplicación o reinicia el backend en una ventana autorizada, conservando la base y el mismo grupo. Comprueba que avanza el commit y que el UUID se refleja una vez en la proyección.

La detención es observable por logs y por el estado del grupo. No hay reanudación automática ni cuarentena durable. La retención limita la ventana de recuperación.

### Alternativas para publicación post-commit

| Alternativa | Coste y garantía |
|---|---|
| Observabilidad, implementada | Cambios acotados y evidencia para EP5. Identifica fallos conocidos, pero no deja un registro durable de pendientes ni cierra la ventana entre commit y envío. |
| Reconciliación controlada | Coste medio. Requiere una fuente que conserve suficiente información para reconstruir stock anterior, motivo, timestamp y UUID. Una fila actual de producto solo representa el estado más reciente. Debe probar idempotencia y distinguir resultados de envío desconocidos. |
| Transactional Outbox | Coste mayor. Persistiría el evento y el cambio de stock juntos, con un proceso que reintente y registre el avance. Requiere tablas, migraciones, retención, deduplicación, monitoreo y autorización. Permite recuperar pendientes mientras se conserve el registro. Los consumidores aún deben tolerar duplicados. |

## RabbitMQ

Ambos publicadores usan mensajes persistentes, `mandatory`, publisher returns y confirms correlacionados. El confirm positivo indica aceptación del broker. Si el exchange no encuentra ruta, el return se registra por separado aunque haya confirm positivo. Si falta respuesta durante 10 s, el resultado se registra como indeterminado. Un éxito de publicación no implica ACK del consumidor. No se reenvía automáticamente desde el callback. [Spring AMQP y confirms/returns](https://docs.spring.io/spring-amqp/reference/amqp/template.html)

Los consumidores principales validan el evento de stock y hacen ACK después de procesarlo. Un inválido recibe NACK sin reencolar. Un error recuperable admite una reentrega y después se rechaza. El broker usa el DLX de la cola cuando está configurado. La topología conserva los exchanges topic y direct, las colas durables y sus bindings. La DLQ complementaria registra metadatos y confirma la recepción tras el diagnóstico. Auditoría, avisos y solicitudes de reposición se registran en logs.

La administración conserva consultas de negocio y JWT con rol administrativo o scope delegado `OT.Admin`. Kafka Admin exige rol explícito. Las escrituras RabbitMQ requieren `demo.*` para la cola, el exchange y las referencias a DLX o binding. Los nombres que la aplicación declara quedan reservados incluso si se configuraron con ese prefijo. Borrar o purgar exige `confirm` con el nombre exacto. En un binding se confirma el nombre de la cola.

### Disponibilidad

Dos nodos cumplen la topología académica. Las colas clásicas inspeccionadas viven en `rabbit1`. Configurar varias direcciones en `SPRING_RABBITMQ_ADDRESSES` permite intentar reconectar por el segundo nodo, pero no replica ni recupera una cola cuyo nodo está fuera de servicio. Spring AMQP repone conexiones y canales ante fallos. Una operación que estaba en curso puede tener resultado desconocido.

Una quorum queue con dos miembros requiere que ambos estén disponibles para formar mayoría. Para alta disponibilidad real, evaluar tres nodos en dominios de fallo distintos y migrar mediante colas nuevas, con verificación de consumidores, bindings, confirms, failover y restauración. Esta fase conserva los argumentos y tipos de las colas existentes. [Quorum queues de RabbitMQ 3.13](https://www.rabbitmq.com/docs/3.13/quorum-queues)

### Prueba con RabbitMQ real aislado

Antes de crear recursos, obtener autorización específica. Usar la imagen RabbitMQ 3.13 disponible localmente y generar un sufijo aleatorio para un contenedor, red, usuario y vhost exclusivos de esta ejecución. Publicar solo AMQP en `127.0.0.1` mediante un puerto libre de 49152–65535. Usar almacenamiento efímero y una contraseña aleatoria de prueba, conservada fuera de Git. No publicar management ni montar volúmenes existentes.

Verificar por ID que el contenedor está sano, unido únicamente a su red y con el puerto y vhost previstos. La prueba requiere `CLOUDSTOCK_ISOLATED_RABBIT_TEST=true` y las variables `CLOUDSTOCK_TEST_RABBIT_PORT`, `CLOUDSTOCK_TEST_RABBIT_USER`, `CLOUDSTOCK_TEST_RABBIT_VHOST` y `CLOUDSTOCK_TEST_RABBIT_PASSWORD`. El usuario debe empezar por `cloudstock-test-` y coincidir con el vhost. La prueba fuerza el destino loopback y esas credenciales por encima de la configuración general. Kafka y ZooKeeper son embebidos y H2 está en memoria.

Desde `backend`, con JDK 21, ejecutar `mvnw.cmd -Dtest=InventarioMensajeriaAisladaTest test`. Comprueba proyecciones Kafka y ACK de notificaciones y reposición. Al terminar, guardar el resultado saneado y limpiar solo el contenedor, la red y el almacenamiento temporal identificados al inicio. Verificar después que los seis contenedores y los hashes H2 principales coinciden con la línea base.
