# Demostración EP6 de CloudStock Pro

Ejecutar este escenario después de autorizar la demostración, en un entorno con datos descartables. Para una prueba aislada, ejecutar el backend con H2 en memoria, brokers Kafka y RabbitMQ independientes, grupos de consumo exclusivos, puertos distintos y las URLs del frontend apuntando a ese backend. Mantener MSAL y Spring Security activos. No guardar ni mostrar JWT.

1. Iniciar sesión como administrador con Microsoft Entra ID y abrir **Inventario**. Verificar la visibilidad de crear, editar y eliminar. Repetir la consulta con un lector y con un usuario que tenga un scope delegado, si hay cuentas de demostración autorizadas.
2. Crear un producto demo con SKU único y un stock superior al umbral Kafka configurado. Registrar el valor inicial. Aumentar el stock y después reducirlo hasta el umbral o por debajo de él. Registrar UTC y duración HTTP de cada cambio.
3. Abrir Kafka UI en el entorno de demostración. Buscar la clave del producto en los tópicos de movimientos y alertas. Anotar UUID, partición y offset. Validar que la alerta y su movimiento comparten UUID.
4. Abrir **Historial** desde el producto. Verificar creación, entrada y salida, stocks anterior y nuevo, variación, fecha y responsable. Probar el orden, los filtros de la página y la actualización manual.
5. Abrir **Analítica**. Comparar movimientos y unidades acumuladas antes y después de los cambios. Registrar la fecha de procesamiento y cuándo cambió la vista tras una consulta exitosa.
6. Abrir **Alertas Kafka** y comprobar el stock registrado, el umbral del evento y el enlace de correlación. Una subida posterior cambia el stock vigente de Inventario y el evento histórico sigue visible.
7. Consultar en Kafka UI o con `kafka-consumer-groups --describe` los grupos de historial, analítica y alertas del entorno de demostración. Registrar miembros, asignaciones, offsets y lag. Usar el listener interno `kafka1:29092` al consultar desde los contenedores.

## Medición en la Fase 7

Usar relojes sincronizados y una fila por UUID. Capturar inicio y respuesta del cambio HTTP, confirm de publicación Kafka con partición y offset, momento de procesamiento y persistencia cuando los logs lo acrediten, primera respuesta REST con el UUID y primera renderización visible. La fecha del movimiento es la fecha del evento. `ultimoProcesamiento` corresponde a la proyección analítica y no sustituye una marca exacta de commit de las otras proyecciones. Si falta esa marca, registrar el intervalo entre consumo observado y primera respuesta REST. La diferencia entre la primera disponibilidad REST y la actualización visual incluye la espera del polling y el tiempo de la consulta. No presentar ese intervalo como latencia push.

## Verificación visual

Probar teclado, foco, nombres de campos y tablas en escritorio y móvil. Simular en un entorno de prueba una respuesta lenta, una consulta vacía, un fallo transitorio, 401 y 403. Comprobar que la tabla anterior permanece visible durante fallos transitorios, que no aparecen controles de escritura sin permiso y que navegar fuera de la vista detiene sus consultas.

## Demostración de nueve minutos

| Tiempo | Demostración | Evidencia que se debe capturar |
|---|---|---|
| 0:00–0:50 | Arquitectura y aislamiento. Distinguir clúster principal RF 3 del bloque funcional que publica eventos sintéticos. | Diagrama y lista de contenedores, sin datos de entorno. |
| 0:50–1:40 | Login Entra y acceso a Inventario y Categorías. | Inventario tras login, con identidad personal oculta si aparece. |
| 1:40–3:10 | Categoría y SKU sintéticos. Crear stock 12 y editar 17, 5 y 2. | Respuestas HTTP sin cabeceras de autenticación y stock final. |
| 3:10–4:35 | Historial, filtros, analítica y alerta crítica. Contrastar creación con entradas. | Movimientos, métricas y alerta del SKU. |
| 4:35–6:00 | Kafka UI, brokers, tópicos, particiones, ISR, grupos, offsets y lag. | Topología principal de solo lectura y grupos del clúster de pruebas. |
| 6:00–7:15 | Administración Kafka y RabbitMQ con recursos demo descartables. | Operaciones sobre recursos demo y confirmación de borrado de esos recursos. |
| 7:15–8:15 | Evidencia de recuperación e idempotencia. Distinguir confirmación del broker, ACK y DLQ. | Resultados de pruebas, log filtrado o cola temporal con mensaje de prueba. |
| 8:15–9:00 | Límites reales y publicación bloqueada. | Matriz de evidencias y resumen de escaneos, sin secretos. |

Las capturas deben corresponder a ejecuciones observadas. Ocultar tokens, credenciales, cabeceras de autorización, datos personales y variables de entorno. Diferenciar latencia Kafka, disponibilidad REST y demora del polling.
