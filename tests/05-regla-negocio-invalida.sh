#!/usr/bin/env bash
# Prueba 5: regla de negocio invalida -> la operacion no se ejecuta (409)
set -euo pipefail
cd "$(dirname "$0")"; source common.sh
: "${TOKEN_FUNCIONARIO:?Exporta TOKEN_FUNCIONARIO con un Access Token real de ROLE_FUNCIONARIO}"
: "${TRAMITE_ID:?Exporta TRAMITE_ID con el id de un tramite recien creado (estado INGRESADO)}"

STATUS=$(curl -s -o /dev/null -w "%{http_code}" -X PATCH "$BASE_URL/api/requests/$TRAMITE_ID/estado" \
    -H "Authorization: Bearer $TOKEN_FUNCIONARIO" -H "Content-Type: application/json" \
    -d '{"nuevoEstado": "EN_TERRENO"}')
check_status "Saltar de INGRESADO a EN_TERRENO sin ADMITIR" 409 "$STATUS"
