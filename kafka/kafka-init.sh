#!/bin/bash
# Crea (si no existen) los 2 tópicos del caso y alinea su configuración. Idempotente.
#   3 particiones + factor de replicación 3 + retention.ms + cleanup.policy + min.insync.replicas
set -e
BS="kafka-1:9092,kafka-2:9092,kafka-3:9092"

crear() {   # nombre  retention.ms  cleanup.policy
  kafka-topics --bootstrap-server "$BS" --create --if-not-exists --topic "$1" \
    --partitions 3 --replication-factor 3 \
    --config retention.ms="$2" --config cleanup.policy="$3" --config min.insync.replicas=2
  # si ya existía, se alinea la configuración
  kafka-configs --bootstrap-server "$BS" --entity-type topics --entity-name "$1" \
    --alter --add-config retention.ms="$2",cleanup.policy="$3",min.insync.replicas=2
}

crear "${TOPIC_EVENTOS:-tramites-eventos}"    604800000  delete     # 7 días  - eventos de negocio
crear "${TOPIC_AUDITORIA:-tramites-auditoria}" 2592000000 delete    # 30 días - trazabilidad

echo "=== Estado de los tópicos ==="
kafka-topics --bootstrap-server "$BS" --describe --topic "${TOPIC_EVENTOS:-tramites-eventos}"
kafka-topics --bootstrap-server "$BS" --describe --topic "${TOPIC_AUDITORIA:-tramites-auditoria}"
echo "Tópicos listos."
