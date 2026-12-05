#!/usr/bin/env bash
# Prueba 4: token valido pero sin el rol necesario -> 403
set -euo pipefail
cd "$(dirname "$0")"; source common.sh
: "${TOKEN_VECINO:?Exporta TOKEN_VECINO con un Access Token real de un usuario ROLE_VECINO}"

STATUS=$(curl -s -o /dev/null -w "%{http_code}" "$BASE_URL/api/requests" \
    -H "Authorization: Bearer $TOKEN_VECINO")
check_status "Vecino intenta listar TODOS los tramites" 403 "$STATUS"

STATUS=$(curl -s -o /dev/null -w "%{http_code}" -X POST "$BASE_URL/api/catalog" \
    -H "Authorization: Bearer $TOKEN_VECINO" -H "Content-Type: application/json" \
    -d '{"nombre": "Prueba", "descripcion": "No deberia crearse", "cupoDiario": 5}')
check_status "Vecino intenta crear un tipo de tramite" 403 "$STATUS"
