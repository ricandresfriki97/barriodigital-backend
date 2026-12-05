#!/usr/bin/env bash
: "${BASE_URL:=http://localhost:8080}"

check_status() {
    local descripcion="$1" esperado="$2" obtenido="$3"
    if [[ "$obtenido" == "$esperado" ]]; then
        echo "PASS - $descripcion (HTTP $obtenido)"
    else
        echo "FAIL - $descripcion (esperado $esperado, obtenido $obtenido)"
    fi
}
