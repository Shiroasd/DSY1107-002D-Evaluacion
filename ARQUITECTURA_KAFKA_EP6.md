# Arquitectura Kafka para EP6

La instalación anterior usaba dos brokers, un ZooKeeper standalone y RF 2. La configuración EP6 usa tres brokers Confluent Platform 7.6.11 y un ensemble ZooKeeper 3.8.6 de tres participantes. Los nodos están en la red privada `inventario-kafka_kafka-net` y los servicios se ejecutan en un solo host físico.

```mermaid
flowchart LR
    B[Spring Boot local] --> K[Kafka 1, 2 y 3]
    U[Kafka UI] --> K
    K --> Z[ZooKeeper 1, 2 y 3]
    K --> T[Movimientos y alertas]
    B --> R[RabbitMQ 1 y 2]
    B --> H[H2 persistente local]
```

| Servicio | Listener interno | Puerto del host |
|---|---|---|
| Kafka 1 | `kafka1:29092` | `127.0.0.1:9092` |
| Kafka 2 | `kafka2:29092` | `127.0.0.1:9093` |
| Kafka 3 | `kafka3:29092` | `127.0.0.1:9094` |
| ZooKeeper 1, 2, 3 | `2181` cliente, `2888` quorum, `3888` elección | Sin publicar |
| Kafka UI | `8080` | `127.0.0.1:8085` |

Kafka UI usa los tres listeners internos. Spring Boot local usa `localhost:9092,localhost:9093,localhost:9094` por defecto. Los servidores son configurables con `KAFKA_BOOTSTRAP_SERVERS`. En el perfil AWS, suministra los brokers del entorno antes de habilitar Kafka.

Los brokers 1 y 2 usan copias de corte en `kafka1-data-rf3` y `kafka2-data-rf3`. El broker 3 usa `kafka3-data`. Los tres ZooKeeper tienen sus propios volúmenes de datos y logs transaccionales. Los nombres de volumen se prefijan con el proyecto Compose. Los cuatro volúmenes originales quedan reservados para recuperación.

## Tópicos y disponibilidad

Ambos tópicos conservan tres particiones, retención de 604800000 ms, `cleanup.policy=delete`, RF 3 y `min.insync.replicas=2`. Las seis particiones tienen réplica en cada broker y dos líderes por broker. `acks=all` y min ISR 2 permiten confirmar escrituras con un broker fuera si los dos restantes están sincronizados. El ensemble ZooKeeper exige mayoría de dos y tiene un líder y dos seguidores mientras los tres estén sanos.

El `__consumer_offsets` existente conserva su RF 2 y sus metadatos. El valor por defecto de RF de futuros tópicos internos es 3. El tópico transaccional nuevo usaría min ISR 2. Configurar el default del broker no cambia tópicos ya creados.

## Consultas de presentación

```powershell
docker compose -f docker/docker-compose.kafka.yml config --quiet
docker compose -f docker/docker-compose.kafka.yml ps
$k = 'inventario-kafka-kafka1-1'
docker exec $k kafka-cluster cluster-id --bootstrap-server kafka1:29092
docker exec $k kafka-topics --bootstrap-server kafka1:29092 --describe --topic 'inventario\.(movimientos|alertas)'
docker exec $k kafka-consumer-groups --bootstrap-server kafka1:29092 --list
docker exec $k kafka-consumer-groups --bootstrap-server kafka1:29092 --describe --group '<grupo-demo>' --members --verbose
docker exec $k kafka-consumer-groups --bootstrap-server kafka1:29092 --describe --group '<grupo-demo>'
docker exec $k kafka-get-offsets --bootstrap-server kafka1:29092 --topic '<topico-demo>' --time -2
docker exec $k kafka-get-offsets --bootstrap-server kafka1:29092 --topic '<topico-demo>' --time -1
```

Usa un tópico `demo.*` para publicar, simular caída de un broker o ZooKeeper y demostrar rebalanceo con dos y tres miembros. Conserva primero una captura con ISR completo. Comprueba asignaciones, commits, lag por partición y su suma. El lag queda indeterminado si no existe un commit válido. Para comparar configuraciones, consulta los tópicos y grupos en Kafka UI en `http://localhost:8085`. Las operaciones REST protegidas se describen en la [guía de administración](IMPLEMENTACION_HISTORIAL_KAFKA.md#api-de-administración). La evidencia REST con JWT real de Entra queda para la validación autorizada de esa etapa.
