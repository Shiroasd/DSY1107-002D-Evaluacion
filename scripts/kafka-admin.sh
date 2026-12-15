#!/usr/bin/env bash
set -euo pipefail

CONTAINER="${KAFKA_CONTAINER:-inventario-kafka-kafka1-1}"
BOOTSTRAP="${KAFKA_INTERNAL_BOOTSTRAP:-kafka1:29092}"

usage() {
  cat <<'EOF'
Uso: bash scripts/kafka-admin.sh <accion> [argumentos]

Acciones disponibles:
  cluster-info
  topics-list
  topic-describe [topic_regex]
  topic-create <demo.topic> [partitions=3] [rf=3] [retention_ms=604800000] [cleanup=delete]
  topic-alter-config <demo.topic> <retention_ms> [cleanup=delete]
  topic-alter-partitions <demo.topic> <total_partitions>
  topic-delete <demo.topic> <confirm_topic>
  groups-list
  group-describe [group_id]
  topic-offsets <topic>
EOF
}

assert_demo_topic() {
  local name="${1:-}"
  if [[ ! "$name" =~ ^demo\.[a-zA-Z0-9][a-zA-Z0-9._-]{0,243}$ ]]; then
    echo "Error: operacion restringida a topicos con prefijo 'demo.'." >&2
    exit 1
  fi
}

action="${1:-}"
shift || true

case "$action" in
  cluster-info)
    docker exec "$CONTAINER" kafka-cluster cluster-id --bootstrap-server "$BOOTSTRAP"
    ;;
  topics-list)
    docker exec "$CONTAINER" kafka-topics --bootstrap-server "$BOOTSTRAP" --list
    ;;
  topic-describe)
    target="${1:-inventario\.(movimientos|alertas)(\.dlq)?}"
    docker exec "$CONTAINER" kafka-topics --bootstrap-server "$BOOTSTRAP" --describe --topic "$target"
    ;;
  topic-create)
    topic="${1:?Indique nombre demo.*}"
    assert_demo_topic "$topic"
    parts="${2:-3}"
    rf="${3:-3}"
    ret="${4:-604800000}"
    policy="${5:-delete}"
    docker exec "$CONTAINER" kafka-topics --bootstrap-server "$BOOTSTRAP" --create \
      --topic "$topic" --partitions "$parts" --replication-factor "$rf" \
      --config "retention.ms=$ret" --config "cleanup.policy=$policy"
    ;;
  topic-alter-config)
    topic="${1:?Indique nombre demo.*}"
    assert_demo_topic "$topic"
    ret="${2:?Indique retention.ms}"
    policy="${3:-delete}"
    docker exec "$CONTAINER" kafka-configs --bootstrap-server "$BOOTSTRAP" --alter \
      --entity-type topics --entity-name "$topic" \
      --add-config "retention.ms=$ret,cleanup.policy=$policy"
    ;;
  topic-alter-partitions)
    topic="${1:?Indique nombre demo.*}"
    assert_demo_topic "$topic"
    parts="${2:?Indique total de particiones}"
    docker exec "$CONTAINER" kafka-topics --bootstrap-server "$BOOTSTRAP" --alter \
      --topic "$topic" --partitions "$parts"
    ;;
  topic-delete)
    topic="${1:?Indique nombre demo.*}"
    confirm="${2:-}"
    assert_demo_topic "$topic"
    if [[ "$topic" != "$confirm" ]]; then
      echo "Error: confirme exactamente el nombre del topico como segundo argumento." >&2
      exit 1
    fi
    docker exec "$CONTAINER" kafka-topics --bootstrap-server "$BOOTSTRAP" --delete --topic "$topic"
    ;;
  groups-list)
    docker exec "$CONTAINER" kafka-consumer-groups --bootstrap-server "$BOOTSTRAP" --list
    ;;
  group-describe)
    if [[ -n "${1:-}" ]]; then
      docker exec "$CONTAINER" kafka-consumer-groups --bootstrap-server "$BOOTSTRAP" --describe --group "$1" --members --verbose
    else
      docker exec "$CONTAINER" kafka-consumer-groups --bootstrap-server "$BOOTSTRAP" --describe --all-groups
    fi
    ;;
  topic-offsets)
    topic="${1:?Indique topico}"
    echo "--- Earliest (--time -2) ---"
    docker exec "$CONTAINER" kafka-get-offsets --bootstrap-server "$BOOTSTRAP" --topic "$topic" --time -2
    echo "--- Latest (--time -1) ---"
    docker exec "$CONTAINER" kafka-get-offsets --bootstrap-server "$BOOTSTRAP" --topic "$topic" --time -1
    ;;
  *)
    usage
    exit 2
    ;;
esac
