#!/bin/bash
# Une rabbitmq2 al clúster de rabbitmq1. Idempotente: si ya es parte del clúster, no hace nada.
set -e
echo "$RABBITMQ_ERLANG_COOKIE" > /root/.erlang.cookie
chmod 600 /root/.erlang.cookie

NODO1="rabbit@rabbitmq1"
NODO2="rabbit@rabbitmq2"

for i in $(seq 1 30); do
  if rabbitmqctl -n "$NODO1" await_startup >/dev/null 2>&1 && rabbitmqctl -n "$NODO2" await_startup >/dev/null 2>&1; then
    break
  fi
  echo "Esperando a que ambos nodos esten arriba ($i/30)..."
  sleep 3
done

if rabbitmqctl -n "$NODO2" cluster_status 2>/dev/null | grep -q "$NODO1"; then
  echo "rabbitmq2 ya pertenece al clúster."
else
  echo "Uniendo rabbitmq2 al clúster de rabbitmq1..."
  rabbitmqctl -n "$NODO2" stop_app
  rabbitmqctl -n "$NODO2" reset
  rabbitmqctl -n "$NODO2" join_cluster "$NODO1"
  rabbitmqctl -n "$NODO2" start_app
fi

rabbitmqctl -n "$NODO1" cluster_status
echo "Clúster listo."
