#!/usr/bin/env bash
# Recupera ~/barriodigital-azure.env cuando Cloud Shell se reinició (sesión efímera, sin storage).
# Lee del grupo de recursos lo que creó 01-infra.sh. La contraseña de la BD y la llave SSH
# vivían solo en la sesión anterior, así que se generan nuevas y se aplican a la BD y a la VM.
# Uso: bash 00-recuperar.sh
set -euo pipefail
RG="${RG:-rg-DSY1107}"
OUT="$HOME/barriodigital-azure.env"
VM=vm-barriodigital

echo "== Buscando recursos en $RG =="
LOC=$(az group show -n "$RG" --query location -o tsv)
SWA_NAME=$(az staticwebapp list -g "$RG" --query "[?starts_with(name,'barriodigital-front-')].name | [0]" -o tsv)
DB_SERVER=$(az postgres flexible-server list -g "$RG" --query "[?starts_with(name,'barriodigital-db-')].name | [0]" -o tsv)
[ -n "$SWA_NAME" ] || { echo "No encontré la Static Web App. ¿Terminó 01-infra.sh?"; exit 1; }
[ -n "$DB_SERVER" ] || { echo "No encontré el servidor PostgreSQL. ¿Terminó 01-infra.sh?"; exit 1; }
az vm show -g "$RG" -n "$VM" -o none || { echo "No encontré la VM $VM. ¿Terminó 01-infra.sh?"; exit 1; }
SUF="${DB_SERVER#barriodigital-db-}"
SWA_URL="https://$(az staticwebapp show -n "$SWA_NAME" -g "$RG" --query defaultHostname -o tsv)"
DB_HOST="$DB_SERVER.postgres.database.azure.com"
VM_SIZE=$(az vm show -g "$RG" -n "$VM" --query hardwareProfile.vmSize -o tsv)
VM_IP=$(az vm show -d -g "$RG" -n "$VM" --query publicIps -o tsv)
VM_DNS=$(az vm show -d -g "$RG" -n "$VM" --query fqdns -o tsv)

echo "== Nueva contraseña para la base de datos =="
DB_PASS="Db$(openssl rand -hex 10)A1"
az postgres flexible-server update -g "$RG" -n "$DB_SERVER" --admin-password "$DB_PASS" -o none

echo "== Nueva llave SSH para la VM =="
[ -f "$HOME/.ssh/id_rsa.pub" ] || ssh-keygen -t rsa -b 4096 -N "" -f "$HOME/.ssh/id_rsa" -q
az vm user update -g "$RG" -n "$VM" -u azureuser --ssh-key-value "$(cat "$HOME/.ssh/id_rsa.pub")" -o none

cat > "$OUT" <<VARS
RG=$RG
LOC=$LOC
SUF=$SUF
SWA_NAME=$SWA_NAME
SWA_URL=$SWA_URL
DB_SERVER=$DB_SERVER
DB_HOST=$DB_HOST
DB_PASS=$DB_PASS
VM=$VM
VM_SIZE=$VM_SIZE
VM_IP=$VM_IP
VM_DNS=$VM_DNS
VARS
echo
echo "================ LISTO: datos recuperados ================"
echo "Frontend (Static Web App): $SWA_URL"
echo "VM ($VM_SIZE):              $VM_DNS"
echo "PostgreSQL:                 $DB_HOST"
