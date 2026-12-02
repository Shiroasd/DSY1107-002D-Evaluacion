# Evidencias de la Fase 4

Los archivos operativos quedan fuera de Git en `<ruta-local>\CloudStockPro-Fase4-20261201-155543`. El [procedimiento de migración](MIGRACION_KAFKA_RF3.md) indica cómo restaurar o revertir el corte.

| Verificación | Resultado | Evidencia local |
|---|---|---|
| Respaldos y ensayo de restauración | APROBADA | `SHA256.csv`, `cutover-sha256.csv`, inventarios de los TAR y `rehearsal-approved.txt`. |
| ZooKeeper de tres participantes y metadatos preservados | APROBADA | `main-quorum.txt`, `main-quorum-znode-validation.txt`. |
| Tres brokers y reasignación de seis particiones | APROBADA | `main-brokers.txt`, `main-original-assignment.json`, `main-reassign-rf3.json`, `main-reassign-verify.txt`. |
| Kafka UI disponible con tres brokers y dos tópicos RF 3 | APROBADA | Consulta HTTP y `kafka-ui-rf3.txt`. |
| Producción y consumo con un broker detenido | APROBADA | `demo-one-broker-down.txt`, `demo-last-payload.txt`. |
| Mayoría ZooKeeper tras perder el líder | APROBADA | `demo-zk-leader-down.txt` y lectura de registros demo. |
| Rebalanceo con dos, tres y dos consumidores | APROBADA | `demo-members-two.txt`, `demo-members-three.txt`, `demo-members-after-leave.txt`. |
| Offsets y lag de demo en las tres particiones | APROBADA | `demo-group-offsets.txt`, `demo-offsets--2.txt`, `demo-offsets--1.txt`, `demo-lag-total.txt`. |
| Administración por CLI y limpieza demo | APROBADA | `demo-admin-cli.txt`, `demo-config-confirmed.txt` y `main-topics-after-demo.txt`. |
| REST con JWT real de Entra | PENDIENTE | Reservada para Fase 7. Las regresiones REST con identidad de prueba sí pasaron. |
| Suite aislada con JDK 21, Kafka embebido, H2 en memoria y RabbitMQ real | APROBADA | `maven-final-resumen.txt`. 61 casos aprobados, 0 fallos, 0 errores y 0 omitidos. |

Los tópicos de negocio conservaron sus IDs. Sus rangos inicial/final quedaron en `4/4, 0/0, 0/0` para movimientos y `1/1, 0/0, 0/0` para alertas. El grupo demo confirmó offsets `1, 4, 1` con lag total 0 antes de eliminarse. Tras la limpieza, no se listaron grupos activos o persistidos en el entorno principal. La captura final de infraestructura queda en `final-container-ids.txt`.
