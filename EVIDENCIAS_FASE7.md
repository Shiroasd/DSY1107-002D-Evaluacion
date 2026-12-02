# Evidencias de Fase 7

## Línea base y entorno aislado

Git en develop a99f199; main b0dd6c1. La línea base contiene cambios acumulados de fases anteriores. Git diff --check aprobado. El entorno principal se consulta por lectura.

- Kafka principal `3DMAntgeSOKR0Khjhhgk3Q`. Movimientos `IRUWqosZS3KEZMraeamqbw`, alertas `JUHEpQ06Tju91MwNmUa_Tg`. Ambos con tres particiones, RF 3, tres ISR por partición, minISR 2, siete días de retención y política delete. Rango en partición 0 de 4/4 y 1/1 respectivamente. Las demás particiones quedaron en 0/0. La lista inicial de grupos no mostró entradas.
- ZooKeeper principal con un líder y dos seguidores. RabbitMQ principal con dos nodos y nueve colas sin mensajes listos ni sin ACK. Kafka UI principal HTTP 200.
- Docker disponía de 12 CPU, 7,61 GiB totales y aproximadamente 3,64 GiB disponibles. El disco C tenía aproximadamente 106 GiB disponibles. Se usa un bloque aislado de seis servicios con Kafka de un broker, ZooKeeper de un nodo y PostgreSQL 16, para reservar margen al entorno principal.
- Proyecto temporal `cloudstock-f7-780813ea6d`. Clúster Kafka independiente `SbxkbUT_Sgy2ikhzmqddaA`, grupos propios con sufijos history, metrics y alerts, PostgreSQL temporal y RabbitMQ aislado. Backend y frontend con imágenes `phase6.1`. Únicos puertos de host publicados para la prueba en loopback, 8080 y 4200. HTTP 200 para SPA y sonda, y 401 para Inventario anónimo. El backend completó su arranque después de un timeout transitorio de Kafka. No se utilizó una copia de H2 ni se montaron datos del proyecto principal.

## Matriz operativa EP5 y EP6

| Evaluación e indicador | Funcionalidad y evidencia | Validación |
|---|---|---|
| EP5 · Configuración de cliente, productor y consumidores | `InventarioKafkaConfig.java`, `InventarioKafkaIntegrationTest.java`. Grupos aislados registrados al arrancar. | Arranque y negocio autenticado APROBADOS. |
| EP5 · Evento estructurado e historial | Productores y `MovimientoInventarioController.java`. Evento comparado con fila PostgreSQL y consulta REST. | APROBADA. |
| EP5 · Procesamiento y fallas | `InventarioKafkaRecoveryTest.java`, `InventarioKafkaPersistence.java`. Regresión Maven aislada completada. | APROBADA. |
| EP5 · Tópicos y retención | `kafka-topics --describe` y `kafka-get-offsets` sobre el clúster principal de solo lectura. | Línea base APROBADA. |
| EP5 · Administración y distribución | `KafkaAdminController.java` y `KafkaConsumerGroupService.java`. Rebalanceo demo APROBADO. REST administrativo con rol ADMINISTRADOR aprobado en Postman, según el registro manual del usuario. | Aprobado. |
| EP6 · Topología local | ID del clúster, ISR, quorum ZooKeeper, Kafka UI HTTP 200 y dos RabbitMQ verificados por CLI. | Línea base APROBADA. |
| EP6 · Streaming y UI | Inventario, movimientos, alertas y analítica Angular mediante polling. Flujo APROBADO y latencia del backend medida. T0–T5 completo PENDIENTE. | Parcial. |
| EP6 · Persistencia y empaquetado | Imágenes locales arrancadas con PostgreSQL temporal y sondas. Compose de doce servicios y flujo autenticado. | Arranque por bloques y negocio APROBADOS. Compose completo PENDIENTE. |
| EP6 · Identidad y despliegue | SPA y API protegida. Validación Entra real y permisos AWS. | HTTP 401 y sesión Entra real APROBADOS. AWS fuera del alcance de Fase 7. |

Persisten los dos críticos y ocho altos de Trivy backend, los cuatro altos de npm de producción y Angular 17 fuera de soporte. La publicación sigue bloqueada. La entrega post-commit puede fallar después de confirmar la transacción. La topología actual comparte un host físico. El backend es modular.

Regresión Angular de Fase 7 APROBADA. npm test 6/6, TypeScript sin emisión, builds desarrollo (1,95 MB iniciales) y producción (603,54 kB iniciales). Se usó Node local para la verificación adicional; la candidata servida procede del build Docker compatible de Fase 6.1.

La base PostgreSQL de prueba inició con cero categorías, productos, movimientos, métricas y alertas. Los tres grupos Kafka aislados tienen asignadas las tres particiones correspondientes. Sus log-end offsets empiezan en cero y no hay offsets de consumo confirmados. El proxy devuelve HTTP 401 sin JWT para productos, categorías, movimientos, alertas, analítica y administración Kafka y RabbitMQ. El ingreso real se comprobó posteriormente.

## Evidencia posterior a la confirmación de Entra

El usuario confirmó el inicio de sesión real como ADMINISTRADOR. La sesión abierta se observó en Brave con el formulario Nuevo Producto habilitado y navegación protegida. Para el flujo de escritura se solicitó la operación manual porque la automatización disponible pudo seleccionar la pestaña, pero Windows no entregó geometría para activar los controles web. La comprobación SQL de solo lectura aún no mostró la categoría ni el SKU solicitados. La validación con otra cuenta queda pendiente. La administración REST autenticada se completó después y se registra abajo.

- Maven APROBADO. 63 pruebas, cero fallos, errores u omisiones. JDK 21, release 17, Maven Wrapper, Kafka embebido, cuatro conexiones H2 en memoria y RabbitMQ temporal. Los dos routing keys de negocio recibieron confirmación, con tres ACK de consumidores en la prueba de integración. Registro en `%TEMP%/cloudstock-test-06a004c39b3b-completa.log`. Su entorno de regresión se eliminó por ID.
- RabbitMQ aislado. Se publicó un mensaje inválido sintético. Auditoría y notificaciones emitieron NACK sin reencolar. Cada DLQ correspondiente quedó con una entrega lista. La confirmación HTTP de la herramienta viene seguida de un retorno 127 por CR residual del shell. Los dos NACK y ambas colas confirman que la publicación sí ocurrió.
- Kafka temporal. La primera prueba alcanzó el límite de memoria del broker y terminó con OOM y código 137. Se reinició solo el contenedor validado por ID, con límite de 1200 MiB y heaps de clientes más pequeños. Se observaron 12 mensajes consumidos en el tópico demo, dos miembros con reparto 2+1 y reasignación de tres particiones al miembro restante tras desconectar al otro. Los log-end offsets observados fueron 9, 3 y 0. No se observaron offsets confirmados para la muestra de ese grupo, por lo que el lag apareció como indeterminado. El broker principal no intervino en la prueba.
- Regresión total de Fase 7 hasta este punto: 69 pruebas aprobadas. El entorno de negocio permanece disponible para el flujo autenticado. La limpieza y el cierre se registran al final de este documento.

## Flujo autenticado y comprobaciones internas

El usuario confirmó la creación y la secuencia desde la sesión real de administrador. Las capturas reportaron 12 → 17 → 5 → 2, precio final 1000 CLP y valorización 2000 CLP. En su captura inicial el precio fue 1 CLP y se corrigió en la primera edición. La causa de esa diferencia no se estableció.

PostgreSQL temporal confirmó categoría y producto ID 1, SKU QA-F7-780813, stock 2, precio 1000.00, cuatro movimientos, cuatro IDs analíticos procesados, agregados por producto y global de 4 movimientos, 2 entradas y 17 ingresadas, 2 salidas y 15 retiradas, y una alerta con stock 2 y umbral 3. El identificador be92bd15-e5ba-4ee2-a09e-e0c404393ef2 aparece en la salida final y en la alerta. Los cuatro movimientos tienen IDs distintos. Las seis tablas conservaron la misma huella 78f2ec1c474b365a4f8d3b0d9111a459 después de reiniciar exclusivamente PostgreSQL temporal.

Kafka confirmó cuatro DTO JSON de movimientos en la partición 0, offsets 0–3, y un DTO JSON de alerta en la partición 0, offset 0. Los cinco registros tienen clave 1. La inspección se hizo por partición con auto commit deshabilitado. Los grupos de historial y analítica confirmaron 4/4 y el de alertas 1/1 en partición 0, con lag 0. En particiones 1 y 2 el log-end era 0 y no había offset confirmado, por lo que el lag es indeterminado. El grupo demo quedó con offsets 9, 3 y 0 confirmados, iguales a los log-end de sus respectivas particiones.

Las tres ediciones produjeron confirmaciones RabbitMQ de inventario.stock.modificado en inventario.exchange y ACK de auditoría y notificaciones. La última produjo también confirmación de reposicion.stock.critico y ACK de reposición. Los UUID de AMQP son propios. La correlación con Kafka se hizo por operación y ventana temporal. La prueba inválida de NACK/DLQ fue separada.

| Intervalo observado | Muestras en ms | Mínimo | Máximo | Promedio |
|---|---|---:|---:|---:|
| Timestamp DTO → confirmación de publicación de movimiento | 332.6, 20.3, 9.6, 64.4 | 9.6 | 332.6 | 106.7 |
| Confirmación de publicación → log de historial registrado | 107, 16, 13, 23 | 13 | 107 | 39.75 |

Alerta. Confirmación → log de persistencia 52 ms (una muestra). La métrica final registró procesamiento 85.6 ms después del instante del DTO. Las marcas de confirmación y consumo representan callbacks/logs del backend. No hay marcas comparables de T0, fin REST preciso, disponibilidad REST inicial ni primera visualización Angular. El polling no se confundió con el procesamiento de Kafka.

El flujo de negocio autenticado y su persistencia están APROBADOS. La validación REST administrativa con JWT real se completó posteriormente en Postman, según el registro manual del usuario.

El proxy registró HTTP 201 al crear el producto y HTTP 200 en las ediciones, consultas de catálogo, movimientos, analítica y alertas. La ventana examinada incluye una edición adicional anterior al aumento de stock. Por sí solo el log del proxy no identifica qué campo cambió. Las consultas de alerta se observaron aproximadamente cada cinco segundos durante un tramo de sesión. Docker mantuvo unos 2.16 GiB disponibles con el bloque aislado activo, por lo que el Compose de doce servicios se conserva como PENDIENTE.

## Administración REST autenticada

Resultados manuales de Postman proporcionados por el usuario. La primera consulta sin JWT devolvió HTTP 401 para Kafka y RabbitMQ. Las consultas posteriores con JWT válido devolvieron HTTP 200. El JWT procedió de una sesión Angular autenticada mediante Microsoft Entra ID con rol ADMINISTRADOR. El flujo OAuth interactivo de Postman y el acceso al portal Azure quedan pendientes.

Base común: **/api/v1/admin**.

| # | Método y ruta relativa | HTTP |
|---|---|---:|
| 1 | GET /kafka/topics | 200 |
| 2 | GET /rabbitmq/queues/inventario.auditoria.queue | 200 |
| 3 | GET /kafka/consumer-groups/cloudstock-f7-780813ea6d-history | 200 |
| 4 | POST /kafka/topics | 201 |
| 5 | PATCH /kafka/topics/demo.phase7.rest.780813/config | 204 |
| 6 | PATCH /kafka/topics/demo.phase7.rest.780813/partitions | 204 |
| 7 | GET /kafka/topics/demo.phase7.rest.780813 | 200 |
| 8 | DELETE /kafka/topics/demo.phase7.rest.780813 sin confirmación | 400 |
| 9 | DELETE /kafka/topics/demo.phase7.rest.780813 con confirmación exacta | 204 |
| 10 | POST /rabbitmq/queues | 201 |
| 11 | GET /rabbitmq/queues/demo.phase7.rest.780813 | 200 |
| 12 | DELETE /rabbitmq/queues/demo.phase7.rest.780813 sin confirmación | 400 |
| 13 | DELETE /rabbitmq/queues/demo.phase7.rest.780813 con confirmación exacta | 204 |

El tópico se creó con una partición y se amplió a dos, con **retention.ms=7200000** y **cleanup.policy=delete**. Ambas particiones tenían líder 1, réplicas e ISR completas y minISR1. RF1 corresponde exclusivamente al entorno aislado. El clúster principal utiliza RF3.

Total acumulado de **82 pruebas reportadas**: 63 Maven, 6 frontend y 13 REST manuales. Se cotejó el resumen Maven archivado con 63 pruebas, cero fallos, errores u omisiones y BUILD SUCCESS. Las compilaciones Angular y TypeScript se conservan como evidencia previa. Las comprobaciones de recuperación de infraestructura se registran aparte del conteo.

## Verificaciones independientes del 2 de diciembre de 2026

- Tras el apagado, Docker mostraba backend, frontend y los siete contenedores Kafka principales con salida 255. Backend y frontend temporales permanecieron apagados. ZooKeeper temporal conservó el clúster SbxkbUT_Sgy2ikhzmqddaA y solo el broker 1. El listener privado fue kafka:29092. Los montajes y redes aislados se verificaron por inspección.
- Kafka temporal conservó cuatro movimientos (offsets 0–3) y una alerta (offset 0), todos en partición 0, clave 1 y leídos sin auto commit. Movimientos TopicId z-i2KNlqSWGHmIlbcrFSFA y alertas 9HBCmhz4QqaVlrFi-Rt0lw. Rangos inicio/fin: movimientos 0/4, 0/0, 0/0 y alertas 0/1, 0/0, 0/0. El tópico REST temporal estaba ausente.
- Grupos sin miembros activos. Historial y analítica conservaron commit/fin 4/4 y alertas 1/1 en partición 0, todos con lag 0. Particiones 1 y 2 de negocio sin commits. demo.phase7.rebalance.final conservó 9/9, 3/3, 0/0. demo.phase7.rebalance.group mostró 9/9, 0/3, 0/0, con lag 3 en partición 1.
- PostgreSQL 16 reprodujo WAL tras un apagado abrupto y volvió a aceptar conexiones. Una transacción de solo lectura confirmó una categoría, QA-F7-780813 (stock 2, precio 1000 CLP, valoración 2000 CLP), cuatro movimientos, cuatro IDs analíticos, dos filas de métricas y una alerta (stock 2, umbral 3). Coincidieron los cuatro IDs Kafka/SQL y el evento final/alerta be92bd15-e5ba-4ee2-a09e-e0c404393ef2. Métricas global y de producto: cuatro movimientos, dos entradas, dos salidas, 17 unidades ingresadas y 15 retiradas.
- RabbitMQ temporal recuperó nueve colas clásicas. La cola REST temporal estaba ausente. Todas las colas tenían cero entregas listas y sin ACK, incluidas las dos DLQ que antes tenían una entrega cada una. La causa de la diferencia no quedó establecida. Los logs del backend apagado conservaban los NACK sin reencolar de auditoría y notificaciones (02:02:58.077 UTC), tres confirms de inventario.stock.modificado y seis ACK de auditoría/notificaciones, más un confirm de reposicion.stock.critico y un ACK de reposición. Ventana de negocio 03:49:49–03:51:51 UTC. RabbitMQ principal: rabbit1 y rabbit2 operativos, sin alarmas ni particiones, nueve colas con cero mensajes listos y sin ACK.

### Inventario previo a la limpieza

Cada contenedor y red indicados tiene la etiqueta cloudstock.phase7=cloudstock-f7-780813ea6d. El volumen PostgreSQL tiene la misma etiqueta. Los seis volúmenes anónimos tenían un único usuario cada uno, comprobado contra todos los contenedores, incluidos los apagados. Los nombres de la tabla usan el prefijo cloudstock-f7-780813ea6d.

| Sufijo | ID Docker | Volúmenes exclusivos |
|---|---|---|
| frontend | b34132a817b9 | — |
| backend | a0b1636576fd | — |
| kafka | 45fac6e2c94c | 87320ee61735de750faab179a28ebd690b284bd6096549877290fdf1479c9141 (secrets), e3dfd0270e1d806fd323a4331cf95c889b6b4d9e33be1cdb06a8e40626950266 (datos) |
| zk | 46a8a5b917e6 | 9986a88cdccebed31866bc3cf0df440d3eb50481b242d0c7854e718fd5222af5 (secrets), 518c7ac39eee0cab096ee55168ecd098ffe80db2f4ed504ea1de1f4efea7ebd3 (datos), 91b8d9fc5bc9fc00b7e60ed0e968e8b2823d55195ba52113ff58d595d5a7a4c9 (log) |
| rabbit | 20a9c8d7f3da | cea81bd152646df6bb86a14c7736e8d82b9f29f43af1e09ef2cae450c7729c37 |
| pg | 9052518bac40 | cloudstock-f7-780813ea6d-pg |
| data (red) | da90fcbf7a82 | — |
| web (red) | 35410f31eb82 | — |

## Limpieza y recuperación principal

Se retiraron los seis contenedores, dos redes y siete volúmenes identificados arriba, después de registrar las verificaciones. Las consultas por etiqueta de Fase 7 quedaron vacías para contenedores, redes y volúmenes. Se conservaron las imágenes, respaldos y entornos de verificación anteriores. El inventario comparado de 25 contenedores fuera del conjunto intervenido conservó nombres e IDs. No se ejecutaron operaciones sobre sus datos.

Se verificó RabbitMQ principal y se inició en orden el quorum existente de ZooKeeper, los brokers existentes y Kafka UI. ZooKeeper 2 quedó como líder y ZooKeeper 1 y 3 como seguidores. Los brokers 1, 2 y 3 se registraron. Kafka UI devolvió HTTP 200 en loopback:8085. Los nueve contenedores principales quedaron operativos y Docker informó aproximadamente 2,43 GiB disponibles durante la verificación.

| Tópico principal | TopicId | Inicio/fin por partición (0, 1, 2) |
|---|---|---|
| inventario.movimientos | IRUWqosZS3KEZMraeamqbw | 4/4, 0/0, 0/0 |
| inventario.alertas | JUHEpQ06Tju91MwNmUa_Tg | 1/1, 0/0, 0/0 |

El clúster conservó 3DMAntgeSOKR0Khjhhgk3Q y ambos tópicos conservaron ID, offsets, tres particiones, RF3, tres ISR por partición, minISR2, retención de 604800000 ms y política delete. No se detectaron reasignaciones pendientes ni grupos, igual que en la línea base. Después del arranque, el broker 3 lideraba cuatro particiones y el 1 las otras dos. No se forzó una elección. El tópico interno __consumer_offsets conserva RF2.

Los tres SHA-256 coinciden archivo por archivo con la salida de verificación de la sesión anterior al apagado, registrada el 2 de diciembre a las 01:30:48.635 UTC. También coinciden entre la primera lectura de esta intervención y la comprobación posterior a la limpieza y recuperación.

| Archivo H2 en backend/data | SHA-256 observado |
|---|---|
| inventory-kafka.backup.mv.db | 8314F44971E6B169B93D6B2451B614BF184827C2897C5713B9A8AF73CF0FDE9A |
| inventory-kafka.mv.db | 412A7E24688263F8A9DF6A4482164EF68231B9EB1E2ED2A6C0D802D20465C9A6 |
| inventory-kafka.pre-carga.mv.db | 6A72EF533327E0D2CF1A576CD86157E814A36D8F0A5B35F22B60F68E5F564B1D |

## Evaluación operativa final

Las matrices se basan en los indicadores de la matriz operativa anterior y los documentos locales de arquitectura y demo. La rúbrica académica oficial no se localizó en el repositorio. Los estados describen evidencia técnica.

### EP5

| Indicador | Estado | Evidencia o brecha |
|---|---|---|
| Cliente, productor, consumidores y evento estructurado | Aprobado | Cuatro movimientos y una alerta confirmados en Kafka. Correlación con PostgreSQL y flujo autenticado. |
| Historial, analítica y alertas | Aprobado | Cuatro movimientos, cuatro eventos analíticos, agregados y alerta crítica. |
| Tópicos, retención y distribución | Aprobado | RF3, minISR2, ISR completas y siete días en los tópicos principales. Rebalanceo demostrado en clúster aislado. |
| Grupos, offsets y lag | Aprobado | Commits de negocio preservados y lag 0 donde había commits. Grupo demo final 9, 3, 0. |
| Administración protegida | Aprobado | Consultas y escrituras REST con JWT real según el registro manual del usuario y verificación independiente de las eliminaciones. |
| Procesamiento y recuperación ante fallas | Parcial | Regresión automatizada aprobada. Publicación post-commit puede fallar tras persistir y no hay outbox. La recuperación de consumidores está limitada por retención y no tiene cuarentena durable ni reanudación automática. |

### EP6

| Indicador | Estado | Evidencia o brecha |
|---|---|---|
| Topología y recuperación local | Aprobado | Quorum, tres brokers, dos nodos RabbitMQ y Kafka UI HTTP 200. |
| RabbitMQ, confirms, ACK, NACK y DLQ | Parcial | Flujos positivos y negativos acreditados. Las dos entregas sintéticas ya no aparecieron tras el apagado. Las nueve colas son clásicas. Dos nodos no acreditan tolerancia a la pérdida de un nodo para una cola de quorum. |
| Streaming y Angular | Parcial | Polling, visualización y compilaciones acreditados. Medición HTTP a Angular pendiente. |
| Entra ID y herramientas de administración | Parcial | Autenticación de Angular y JWT real en Postman validados. Portal Azure no disponible para el usuario, OAuth interactivo de Postman pendiente. |
| Persistencia y empaquetado | Parcial | PostgreSQL validado localmente después del reinicio. Base en la nube y operación simultánea de los doce servicios pendientes. |
| Microservicios independientes | Parcial | Backend modular con responsabilidades delimitadas en un único despliegue. |
| AWS y API Manager | Pendiente | Sin despliegue en AWS. API Manager pendiente. |

Kafka y RabbitMQ comparten un host físico. La validación de doce servicios sigue pendiente por disponibilidad de memoria. Las latencias registradas corresponden a timestamps, callbacks y logs del backend. Falta medir el recorrido completo desde la solicitud HTTP hasta la primera visualización en Angular. Se mantienen los bloqueos de publicación documentados en la matriz histórica.

## Estado de cierre

Fase 7 cerrada. Recuperación principal, limpieza temporal y verificación histórica de los tres SHA-256 completadas. Las entregas sintéticas de DLQ quedan documentadas como diferencia del reinicio, con evidencia histórica de NACK y enrutamiento. El inicio de Fase 8 requiere autorización y un alcance acordado. Los pendientes de despliegue y evaluación se mantienen en las matrices.
