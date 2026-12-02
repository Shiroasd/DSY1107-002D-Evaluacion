# Migración y reversión a RF 3

## Respaldos

El directorio de esta ejecución es `<ruta-local>\CloudStockPro-Fase4-20261201-155543`. Conserva `SHA256.csv`, los cuatro archivos TAR originales, el inventario de cada TAR y la copia de las configuraciones y del árbol modificado. El respaldo de corte tiene prefijo `cutover-` y su propio manifiesto `cutover-sha256.csv`. Ambos incluyen datos Kafka, snapshots y logs transaccionales ZooKeeper. Las copias H2 y el patch de desarrollo quedan fuera de Git.

Antes de copiar, detener Kafka UI y los brokers y después ZooKeeper. Con los tres procesos de persistencia detenidos, copiar cada volumen desde un contenedor auxiliar sin red, montándolo en solo lectura. Verificar los listados con `tar.exe -tf` y comparar los hashes con `Get-FileHash`. El ensayo confirmó que los archivos se podían extraer en volúmenes vacíos y que el clúster restaurado conservaba sus identidades, offsets y configuraciones.

## Corte

1. Restaurar datos y logs de ZooKeeper en dos participantes con volúmenes nuevos. El tercero se sincroniza desde el quorum. Compose asigna cada `myid`. Conservar los volúmenes originales.
2. Arrancar primero ZooKeeper. Comprobar un líder y dos seguidores y contrastar `/cluster/id` y los metadatos de los dos tópicos en cada nodo. Esperar la expiración natural de cualquier registro efímero previo en `/brokers/ids`. Los logs del quorum permiten verificar la sincronización de los seguidores.
3. Restaurar los datos Kafka de los brokers 1 y 2 en sus nuevos volúmenes. Iniciar los tres brokers y Kafka UI. Verificar IDs, brokers registrados y offsets antes de cambiar RF.
4. Copiar el JSON objetivo al broker y ejecutar `kafka-reassign-partitions --bootstrap-server kafka1:29092 --reassignment-json-file /tmp/cloudstock-rf3.json --execute`. Guardar el JSON original impreso por Kafka y comprobar las seis particiones con `--verify`. Con ISR completo aplicar `min.insync.replicas=2` a los dos tópicos. Elegir los líderes preferidos solo para esas particiones.
5. Comprobar que los IDs y los rangos de offsets coinciden con la línea base. Confirmar tres réplicas sincronizadas por partición y dos líderes por broker.

En el ensayo se añadió un conjunto de tres mensajes con clave por tópico y un grupo sintético. Las copias migradas y la reversión conservaron los seis mensajes y los commits. Los comandos y artefactos de reasignación se guardan en el directorio de respaldo. [Operaciones de Apache Kafka](https://kafka.apache.org/36/operations/basic-kafka-operations/) · [Archivos de datos de ZooKeeper](https://zookeeper.apache.org/doc/r3.10.0/admin-ops/administrators-guide/data-file-management/)

## Reversión ensayada

Este procedimiento vuelve al punto de corte y se aplica antes de reabrir escrituras de negocio. Si ya hubo escrituras nuevas, detener y respaldar el estado actual antes de acordar una reconciliación.

```powershell
$backup = '<ruta-local>\CloudStockPro-Fase4-20261201-155543'
$original = Join-Path $backup 'workspace/docker/docker-compose.kafka.yml'
$candidate = Join-Path $backup 'compose-rf3.yml'
docker compose -p inventario-kafka -f $candidate stop kafka-ui kafka1 kafka2 kafka3
docker compose -p inventario-kafka -f $candidate stop zookeeper zookeeper2 zookeeper3
docker compose -p inventario-kafka -f $original up -d --wait zookeeper
docker exec inventario-kafka-zookeeper-1 zookeeper-shell zookeeper:2181 ls /brokers/ids
```

Esperar hasta obtener `[]` de `/brokers/ids`. A continuación ejecutar `docker compose -p inventario-kafka -f $original up -d --wait kafka1 kafka2 kafka-ui`. Verificar el ID de clúster, los dos IDs de tópico y sus offsets. Si se perdieran los volúmenes originales, usar los TAR correspondientes para restaurar un juego completo y compatible en volúmenes vacíos antes del arranque. Para restaurar el Compose del repositorio, copiar el archivo original respaldado después de comprobar el rollback.
