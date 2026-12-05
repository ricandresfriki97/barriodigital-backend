#!/usr/bin/env bash
# Operaciones reproducibles de administración con la CLI de Kafka (sin interfaz gráfica).
# Uso:  ./scripts/kafka-cli.sh <comando> [args]      (ejecutar en la carpeta del proyecto)
set -euo pipefail
cd "$(dirname "$0")/.."
BS="kafka-1:9092,kafka-2:9092,kafka-3:9092"
FUNCIONALES="tramites-eventos tramites-auditoria"
K() { docker compose exec -T kafka-1 "$@"; }

case "${1:-ayuda}" in
  topics)        K kafka-topics --bootstrap-server "$BS" --list ;;
  describe)      K kafka-topics --bootstrap-server "$BS" --describe --topic "${2:?uso: describe <topico>}" ;;
  configs)       K kafka-configs --bootstrap-server "$BS" --entity-type topics --entity-name "${2:?uso: configs <topico>}" --describe --all | grep -E "retention.ms|cleanup.policy|min.insync|Dynamic configs|^Topic" || true ;;
  create-temp)   K kafka-topics --bootstrap-server "$BS" --create --topic "${2:?uso: create-temp <nombre> [particiones] [rf]}" \
                   --partitions "${3:-3}" --replication-factor "${4:-3}" --config retention.ms=3600000 ;;
  alter-config)  K kafka-configs --bootstrap-server "$BS" --entity-type topics --entity-name "${2:?uso: alter-config <topico> clave=valor[,clave=valor]}" \
                   --alter --add-config "${3:?falta clave=valor, ej: retention.ms=86400000}" ;;
  delete-temp)   for f in $FUNCIONALES; do [ "${2:?uso: delete-temp <nombre>}" = "$f" ] && { echo "ERROR: '$f' es un tópico funcional; no se elimina."; exit 1; }; done
                 K kafka-topics --bootstrap-server "$BS" --delete --topic "$2" ;;
  groups)        K kafka-consumer-groups --bootstrap-server "$BS" --list ;;
  group)         echo "=== Offsets y LAG ===";  K kafka-consumer-groups --bootstrap-server "$BS" --describe --group "${2:?uso: group <grupo>}"
                 echo; echo "=== Miembros y estado ==="; K kafka-consumer-groups --bootstrap-server "$BS" --describe --group "$2" --members --verbose
                 echo; echo "=== Estado del grupo ===";  K kafka-consumer-groups --bootstrap-server "$BS" --describe --group "$2" --state ;;
  consume)       K kafka-console-consumer --bootstrap-server "$BS" --topic "${2:?uso: consume <topico> [n]}" --from-beginning \
                   --max-messages "${3:-5}" --timeout-ms 10000 \
                   --property print.partition=true --property print.offset=true --property print.key=true ;;
  poison-json)   # JSON corrupto -> el consumidor lo descarta y lo guarda en EVENTOS_FALLIDOS
                 echo '{"eventId":"evt-rota","eventType":' | K kafka-console-producer --bootstrap-server "$BS" --topic tramites-eventos
                 echo "Mensaje corrupto publicado. Revisa: docker compose logs ms-barriodigital-consumer" ;;
  poison-contract) # JSON válido pero incumple el contrato (sin eventId/data) -> falla la validación
                 echo '{"eventId":"","eventType":"TRAMITE_ESTADO_CAMBIADO","occurredAt":"2026-01-01T00:00:00Z"}' | K kafka-console-producer --bootstrap-server "$BS" --topic tramites-eventos
                 echo "Mensaje inválido publicado. Revisa: docker compose logs ms-barriodigital-consumer" ;;
  stop-broker)   docker compose stop "kafka-${2:?uso: stop-broker <1|2|3>}" ;;
  start-broker)  docker compose start "kafka-${2:?uso: start-broker <1|2|3>}" ;;
  *) cat <<'AYUDA'
Comandos:
  topics | describe <t> | configs <t> | create-temp <nombre> [part] [rf] | alter-config <t> k=v | delete-temp <nombre>
  groups | group <grupo> | consume <t> [n]
  poison-json | poison-contract           (prueba de manejo de errores del consumidor)
  stop-broker <1|2|3> | start-broker <n>  (prueba de tolerancia a fallos: ISR y líderes cambian)
AYUDA
  ;;
esac
