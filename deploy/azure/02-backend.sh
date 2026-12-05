#!/usr/bin/env bash
# PASO 3 · Sube el backend a la VM y lo levanta con Docker Compose.
# Antes: sube barriodigital-eft-backend.zip a Cloud Shell (Manage files -> Upload).
# Uso: bash 02-backend.sh <SUBDOMINIO del tenant> <TENANT ID> <CLIENT ID de la app>
#   ej: bash 02-backend.sh barriodigitalricardo 1234abcd-... 9876fedc-...
set -euo pipefail
SUB="${1:?Falta el subdominio del tenant (lo que va antes de .ciamlogin.com / .onmicrosoft.com)}"
TENANT="${2:?Falta el Tenant ID}"
CLIENT="${3:?Falta el Application (client) ID}"
OUT="$HOME/barriodigital-azure.env"
source "$OUT"
ZIP="$HOME/barriodigital-eft-backend.zip"
[ -f "$ZIP" ] || { echo "No encuentro $ZIP: súbelo con Manage files -> Upload."; exit 1; }

grep -q '^TENANT=' "$OUT" || cat >> "$OUT" <<VARS
TENANT_SUB=$SUB
TENANT=$TENANT
CLIENT=$CLIENT
VARS

cat > /tmp/barriodigital.env <<ENV
RABBITMQ_USER=barrio
RABBITMQ_PASSWORD=Rb$(echo "$DB_PASS" | sha256sum | cut -c1-16)
RABBITMQ_ERLANG_COOKIE=$(echo "cookie$DB_PASS" | sha256sum | cut -c1-40)
DB_USER=barriodigital
DB_PASSWORD=$DB_PASS
DB_URL=jdbc:postgresql://$DB_HOST:5432/barriodigital?sslmode=require
KAFKA_UI_USER=admin
KAFKA_UI_PASSWORD=barrio123
JWT_ISSUER_URI=https://$TENANT.ciamlogin.com/$TENANT/v2.0
JWT_JWK_SET_URI=https://$SUB.ciamlogin.com/$TENANT/discovery/v2.0/keys
JWT_AUDIENCES=$CLIENT,api://$CLIENT
JWT_ROLES_CLAIM=roles
CORS_ALLOWED_ORIGINS=http://localhost:4200,$SWA_URL
DEMO_MODE=false
ENV

# Cloud Shell sale a internet con otra IP: se agrega a la regla del SSH para poder copiar el código
CS_IP=$(curl -s https://api.ipify.org || true)
if [ -n "$CS_IP" ]; then
  ACT=$(az network nsg rule show -g "$RG" --nsg-name "${VM}NSG" -n admin-mi-ip --query "sourceAddressPrefixes" -o tsv | tr '\n\t' '  ')
  case " $ACT " in *" $CS_IP "*) ;; *)
    az network nsg rule update -g "$RG" --nsg-name "${VM}NSG" -n admin-mi-ip --source-address-prefixes $ACT "$CS_IP" -o none ;; esac
fi
SSH="ssh -o StrictHostKeyChecking=accept-new -o ConnectTimeout=10 azureuser@$VM_DNS"
echo "== Esperando que Docker esté instalado en la VM =="
for i in $(seq 1 40); do $SSH 'docker compose version' >/dev/null 2>&1 && break; sleep 10; done
echo "== Copiando código y .env a la VM =="
scp -o StrictHostKeyChecking=accept-new "$ZIP" /tmp/barriodigital.env "azureuser@$VM_DNS:~/"
$SSH 'command -v unzip >/dev/null || (sudo apt-get update -qq && sudo apt-get install -y -qq unzip)'
$SSH 'unzip -o -q barriodigital-eft-backend.zip && mv barriodigital.env barriodigital-eft/.env'
echo "== Construyendo y levantando (10-15 min la primera vez) =="
$SSH 'cd barriodigital-eft && docker compose up -d --build 2>&1 | tail -5; sleep 20; docker compose up -d >/dev/null 2>&1; docker compose ps -a --format "{{.Name}} | {{.Status}}"'
echo
echo "================ LISTO: backend en la VM ================"
echo "Prueba (debe dar 401 sin token):  curl -i http://$VM_DNS:8090/api/catalog"
echo "Kafka UI: http://$VM_DNS:8080   ·   RabbitMQ: http://$VM_DNS:15672"
