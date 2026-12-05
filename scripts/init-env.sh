#!/usr/bin/env bash
# Genera .env a partir de .env.example con contraseñas aleatorias (no sobrescribe un .env existente).
set -euo pipefail
cd "$(dirname "$0")/.."
if [ -f .env ]; then echo ".env ya existe: no se modifica."; exit 0; fi
while IFS= read -r linea; do
  case "$linea" in
    *CAMBIA_ESTA_COOKIE_LARGA*) echo "${linea//CAMBIA_ESTA_COOKIE_LARGA/$(openssl rand -hex 24)}" ;;
    *CAMBIA_ESTA_CLAVE*)        echo "${linea//CAMBIA_ESTA_CLAVE/$(openssl rand -hex 12)}" ;;
    *)                          echo "$linea" ;;
  esac
done < .env.example > .env
chmod 600 .env
echo ".env creado. Completa DB_URL (RDS), JWT_ISSUER_URI, JWT_AUDIENCES y CORS_ALLOWED_ORIGINS."
