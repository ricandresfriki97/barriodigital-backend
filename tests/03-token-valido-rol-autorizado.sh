#!/usr/bin/env bash
# Prueba 3: token valido con rol autorizado -> 200/201
set -euo pipefail
cd "$(dirname "$0")"; source common.sh
: "${TOKEN_VECINO:?Exporta TOKEN_VECINO con un Access Token real de un usuario ROLE_VECINO}"

STATUS=$(curl -s -o /dev/null -w "%{http_code}" -X POST "$BASE_URL/api/requests" \
    -H "Authorization: Bearer $TOKEN_VECINO" -H "Content-Type: application/json" \
    -d '{"tipoTramiteId": 1, "descripcion": "Solicitud de prueba", "direccion": "Calle Falsa 123"}')
check_status "Vecino crea un tramite" 201 "$STATUS"

STATUS=$(curl -s -o /dev/null -w "%{http_code}" "$BASE_URL/api/catalog" \
    -H "Authorization: Bearer $TOKEN_VECINO")
check_status "Vecino consulta el catalogo" 200 "$STATUS"
