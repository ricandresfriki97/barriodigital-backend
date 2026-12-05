#!/usr/bin/env bash
# Prueba 2: token invalido (firma corrupta) -> 401.
# Para EXPIRACION real: usa un token real y espera a que venza (60-90 min);
# editar el payload de un JWT real tambien rompe la firma, asi que sirve igual.
set -euo pipefail
cd "$(dirname "$0")"; source common.sh

TOKEN_INVALIDO="eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9.token.corrupto"
STATUS=$(curl -s -o /dev/null -w "%{http_code}" "$BASE_URL/api/requests" \
    -H "Authorization: Bearer $TOKEN_INVALIDO")
check_status "Token invalido en /api/requests" 401 "$STATUS"
