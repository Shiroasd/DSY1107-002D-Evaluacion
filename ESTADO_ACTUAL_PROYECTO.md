# Estado actual de CloudStock Pro

## Resumen ejecutivo

Fases **0–7 completadas**. **Fase 8 parcialmente completada**. Fases 9 y 10 sin iniciar. El sistema local incluye inventario, historial, analítica, alertas críticas, administración Kafka y RabbitMQ, JWT y roles de Microsoft Entra ID, publisher confirms, ACK/NACK, DLQ y reintentos.

| Entorno | Implementado y comprobado | Pendiente |
|---|---|---|
| Local | Backend modular Spring Boot y Angular. Tres ZooKeeper, tres brokers Kafka, Kafka UI y dos RabbitMQ. Dos tópicos de negocio con tres particiones, RF3, minISR2, retención de siete días y grupos independientes. PostgreSQL y Entra con rol ADMINISTRADOR validados localmente. Tres archivos H2 preservados. | Mantener pruebas aisladas y separar evidencias locales de las cloud. |
| AWS real | Ambas EC2 t3.small, EIP, EBS, SG y HTTP API CLOUD preservados. SSH recuperado. JAR anterior Spring Boot 3.3.3 con H2 en memoria y escucha en loopback. Recuperación AMQP con cuenta dedicada, dos nodos y seis consumidores. Respaldos externos cifrados verificados. | HTTPS público no confiable, CORS y Entra cloud pendientes. CLOUD mantiene origen HTTP. Backend y frontend actualizados aún sin desplegar. |
| AWS objetivo | Diseño preparado con EC2 backend de mayor capacidad, PostgreSQL RDS privado y Compose AWS. EBS del backend sigue en 8 GiB. Autorizado a 40 GiB sujeto a saldo y tiempo. DryRunOperation favorable y estimación USD 2,56/mes. | Ampliación EC2 bloqueada por IAM. RDS, tres ZooKeeper, tres brokers, Kafka UI, integración segura, rendimiento y pruebas cloud pendientes. |

## Pruebas comprobadas previamente

- Maven **63 aprobadas**, 0 fallos, errores u omisiones, con RabbitMQ temporal y Kafka embebido.
- Frontend **6 aprobadas**, TypeScript, builds de desarrollo y producción y empaquetado JAR aprobados.
- **13 pruebas REST manuales locales**, Compose validado y mensaje DLQ persistente tras reinicio de broker aislado.
- La autenticación local, la persistencia local y la validación del JAR anterior en AWS son evidencias diferentes.

## Limitaciones y referencias

Backend modular en un solo despliegue. La topología cloud prevista ubica mensajería en una EC2 y comparte un dominio de fallo. Las colas clásicas actuales no acreditan replicación. La publicación posterior al commit tiene una ventana de pérdida sin outbox. AWS Academy y Entra condicionan el cierre. El panel debe confirmar saldo y tiempo antes de operar EBS. Consulta [Fase 7](EVIDENCIAS_FASE7.md), [Fase 8](EVIDENCIAS_FASE8.md), [AWS real y objetivo](ARQUITECTURA_AWS_FASE8.md), [bloqueos](DIAGNOSTICO_BLOQUEOS_FASE8.md) y [tareas](TAREAS_PENDIENTES.md).
