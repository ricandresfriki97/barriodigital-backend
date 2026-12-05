#!/usr/bin/env bash
# Prueba 1: sin token -> 401
set -euo pipefail
cd "$(dirname "$0")"; source common.sh

STATUS=$(curl -s -o /dev/null -w "%{http_code}" "$BASE_URL/api/requests")
check_status "Sin token en /api/requests" 401 "$STATUS"

STATUS=$(curl -s -o /dev/null -w "%{http_code}" "$BASE_URL/api/catalog")
check_status "Sin token en /api/catalog" 401 "$STATUS"
