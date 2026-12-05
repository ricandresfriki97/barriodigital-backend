#!/usr/bin/env bash
# Prueba 6: regla de negocio valida -> se completa (200) y devuelve el JSON esperado
set -euo pipefail
cd "$(dirname "$0")"; source common.sh
: "${TOKEN_FUNCIONARIO:?Exporta TOKEN_FUNCIONARIO con un Access Token real de ROLE_FUNCIONARIO}"
: "${TRAMITE_ID:?Exporta TRAMITE_ID con el id de un tramite recien creado (estado INGRESADO)}"

RESPONSE=$(curl -s -w "\n%{http_code}" -X PATCH "$BASE_URL/api/requests/$TRAMITE_ID/estado" \
    -H "Authorization: Bearer $TOKEN_FUNCIONARIO" -H "Content-Type: application/json" \
    -d '{"nuevoEstado": "ADMITIDO"}')
STATUS=$(echo "$RESPONSE" | tail -n1)
BODY=$(echo "$RESPONSE" | sed '$d')
check_status "Admitir un tramite INGRESADO (transicion valida)" 200 "$STATUS"
echo "Respuesta: $BODY"
