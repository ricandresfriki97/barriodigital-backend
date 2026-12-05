#!/usr/bin/env bash
# PASO 1 · Infraestructura en el grupo de recursos del curso:
#   - Azure Static Web Apps (frontend)      - Azure Database for PostgreSQL (base de datos cloud)
#   - VM Ubuntu con Docker (backend: microservicios + RabbitMQ + Kafka)
# Ejecutar en Azure Cloud Shell (Bash):   bash 01-infra.sh <TU IP pública>
# Se puede volver a ejecutar: lo que ya existe se reutiliza (pasa SUF=<número> para usar los mismos nombres).
set -uo pipefail
MYIP="${1:?Uso: bash 01-infra.sh <tu IP pública, ej. 186.189.92.56>}"
RG="${RG:-rg-DSY1107}"
OUT="$HOME/barriodigital-azure.env"
SUF="${SUF:-$RANDOM}"
LOC="${LOC:-$(az group show -n "$RG" --query location -o tsv)}"
DB_PASS="${DB_PASS:-Db$(openssl rand -hex 10)A1}"
# Regiones a probar si la del grupo no tiene el tamaño disponible (suscripciones de estudiante tienen restricciones)
REGIONES="$LOC eastus centralus westus3 southcentralus westus2 canadacentral brazilsouth"
echo "Grupo: $RG · Región base: $LOC · Sufijo: $SUF"

echo "== 1/3 Static Web App (frontend) =="
SWA_NAME="barriodigital-front-$SUF"
if ! az staticwebapp show -n "$SWA_NAME" -g "$RG" -o none 2>/dev/null; then
  az staticwebapp create -n "$SWA_NAME" -g "$RG" -l eastus2 --sku Free -o none || exit 1
fi
SWA_URL="https://$(az staticwebapp show -n "$SWA_NAME" -g "$RG" --query defaultHostname -o tsv)"
echo "Frontend: $SWA_URL"

echo "== 2/3 Azure Database for PostgreSQL (tarda 5-10 min) =="
# Si un intento falla, Azure deja el nombre "reservado" en esa región; por eso cada intento usa un nombre nuevo
DB_SERVER=$(az postgres flexible-server list -g "$RG" --query "[?starts_with(name,'barriodigital-db-$SUF')].name | [0]" -o tsv)
DB_LOC=""
if [ -n "$DB_SERVER" ]; then
  DB_LOC=$(az postgres flexible-server show -g "$RG" -n "$DB_SERVER" --query location -o tsv)
  az postgres flexible-server update -g "$RG" -n "$DB_SERVER" --admin-password "$DB_PASS" -o none
else
  N=0
  for R in $REGIONES; do
    for S in Burstable:Standard_B1ms Burstable:Standard_B2s GeneralPurpose:Standard_D2ds_v5 GeneralPurpose:Standard_D2s_v3; do
      N=$((N+1)); DB_SERVER="barriodigital-db-$SUF-$N-$RANDOM"
      echo "Probando PostgreSQL ${S#*:} en $R ($DB_SERVER)..."
      if az postgres flexible-server create -g "$RG" -n "$DB_SERVER" -l "$R" \
          --tier "${S%%:*}" --sku-name "${S#*:}" --storage-size 32 --version 16 \
          --admin-user barriodigital --admin-password "$DB_PASS" \
          --public-access None --yes -o none 2>/tmp/db-err.txt; then
        DB_LOC="$R"; break 2
      fi
      grep -m1 -i "message\|error" /tmp/db-err.txt || tail -1 /tmp/db-err.txt
    done
  done
fi
[ -n "$DB_LOC" ] || { echo "No se pudo crear PostgreSQL en ninguna región. Manda captura del error."; exit 1; }
# Acceso público ON (solo entran las IPs de las reglas de firewall de abajo: la VM y tu IP)
az postgres flexible-server update -g "$RG" -n "$DB_SERVER" --public-access Enabled -o none
az postgres flexible-server db create -g "$RG" --server-name "$DB_SERVER" --name barriodigital -o none 2>/dev/null || true
DB_HOST="$DB_SERVER.postgres.database.azure.com"
echo "PostgreSQL en $DB_LOC: $DB_HOST"

echo "== 3/3 VM Ubuntu con Docker =="
cat > /tmp/cloud-init.yaml <<'CI'
#cloud-config
runcmd:
  - curl -fsSL https://get.docker.com | sh
  - usermod -aG docker azureuser
  - apt-get install -y unzip
CI
VM=vm-barriodigital
CREATED=""
[ -f "$HOME/.ssh/id_rsa.pub" ] || ssh-keygen -t rsa -b 4096 -N "" -f "$HOME/.ssh/id_rsa" -q
if az vm show -g "$RG" -n "$VM" -o none 2>/dev/null; then
  CREATED=$(az vm show -g "$RG" -n "$VM" --query hardwareProfile.vmSize -o tsv)
  az vm user update -g "$RG" -n "$VM" -u azureuser --ssh-key-value "$(cat "$HOME/.ssh/id_rsa.pub")" -o none
else
  # Primero la región de la base de datos (menos latencia), luego las demás
  for R in $DB_LOC $REGIONES; do
    for SIZE in Standard_D4s_v5 Standard_D4as_v5 Standard_D4ds_v5 Standard_B4ms Standard_D4s_v3 Standard_D4as_v4 Standard_E2s_v5; do
      echo "Probando VM $SIZE en $R..."
      if az vm create -g "$RG" -n "$VM" -l "$R" --image Ubuntu2204 --size "$SIZE" \
          --admin-username azureuser --ssh-key-values "$HOME/.ssh/id_rsa.pub" --os-disk-size-gb 64 \
          --public-ip-sku Standard --public-ip-address-dns-name "barriodigital-$SUF" \
          --custom-data /tmp/cloud-init.yaml --nsg-rule NONE -o none 2>/tmp/vm-err.txt; then
        CREATED="$SIZE"; break 2
      fi
      tail -1 /tmp/vm-err.txt
      # Si quedó algo a medio crear, se limpia antes del siguiente intento
      az vm delete -g "$RG" -n "$VM" --yes -o none 2>/dev/null || true
      az network nic delete -g "$RG" -n "${VM}VMNic" -o none 2>/dev/null || true
      az network public-ip delete -g "$RG" -n "${VM}PublicIP" -o none 2>/dev/null || true
      az network nsg delete -g "$RG" -n "${VM}NSG" -o none 2>/dev/null || true
      az network vnet delete -g "$RG" -n "${VM}VNET" -o none 2>/dev/null || true
    done
  done
fi
[ -n "$CREATED" ] || { echo "No se pudo crear la VM con ningún tamaño. Manda captura del error."; exit 1; }
NSG="${VM}NSG"
# 8090 = BFF: lo llama Azure API Management desde internet (el BFF igual valida el JWT)
az network nsg rule create -g "$RG" --nsg-name "$NSG" -n bff-desde-apim --priority 1000 --access Allow \
  --protocol Tcp --direction Inbound --destination-port-ranges 8090 --source-address-prefixes Internet -o none
# Paneles de administración y SSH: solo desde tu IP (y Cloud Shell, que usa otra IP para el SSH)
CS_IP=$(curl -s https://api.ipify.org || true)
az network nsg rule create -g "$RG" --nsg-name "$NSG" -n admin-mi-ip --priority 1010 --access Allow \
  --protocol Tcp --direction Inbound --destination-port-ranges 22 8080 8083 8084 8086 15672 15673 \
  --source-address-prefixes "$MYIP" ${CS_IP:+"$CS_IP"} -o none
VM_IP=$(az vm show -d -g "$RG" -n "$VM" --query publicIps -o tsv)
VM_DNS=$(az vm show -d -g "$RG" -n "$VM" --query fqdns -o tsv)
# La base de datos solo acepta a la VM (y a tu IP, para revisarla)
az postgres flexible-server firewall-rule create -g "$RG" --server-name "$DB_SERVER" --name vm --start-ip-address "$VM_IP" --end-ip-address "$VM_IP" -o none
az postgres flexible-server firewall-rule create -g "$RG" --server-name "$DB_SERVER" --name mi-ip --start-ip-address "$MYIP" --end-ip-address "$MYIP" -o none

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
VM_SIZE=$CREATED
VM_IP=$VM_IP
VM_DNS=$VM_DNS
VARS
echo
echo "================ LISTO: infraestructura ================"
echo "Frontend (Static Web App): $SWA_URL"
echo "VM ($CREATED):              $VM_DNS"
echo "PostgreSQL ($DB_LOC):       $DB_HOST"
echo "Datos guardados en $OUT"
