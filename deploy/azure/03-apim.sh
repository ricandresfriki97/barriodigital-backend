#!/usr/bin/env bash
# PASO 4 · API Manager: Azure API Management (plan Consumption) con política validate-jwt (Entra ID) -> BFF en la VM.
# Uso: bash 03-apim.sh <tu correo>
set -euo pipefail
EMAIL="${1:?Uso: bash 03-apim.sh <tu correo>}"
OUT="$HOME/barriodigital-azure.env"
source "$OUT"
APIM="barriodigital-apim-$SUF"

echo "== Creando API Management (Consumption, tarda 5-15 min) =="
az apim create -g "$RG" -n "$APIM" -l "$LOC" --sku-name Consumption \
  --publisher-email "$EMAIL" --publisher-name "BarrioDigital" -o none

echo "== API 'barriodigital' -> BFF en la VM =="
az apim api create -g "$RG" --service-name "$APIM" --api-id barriodigital --display-name "BarrioDigital API" \
  --path "bd" --service-url "http://$VM_DNS:8090" --protocols https --subscription-required false -o none
for M in GET POST PUT PATCH DELETE OPTIONS; do
  az apim api operation create -g "$RG" --service-name "$APIM" --api-id barriodigital \
    --operation-id "todo-$(echo $M | tr '[:upper:]' '[:lower:]')" --display-name "$M /*" \
    --method "$M" --url-template "/*" -o none
done

echo "== Política: CORS + validate-jwt (valida el token de Entra ID ANTES del backend) =="
POLICY=$(cat <<XML
<policies>
  <inbound>
    <base />
    <cors allow-credentials="false">
      <allowed-origins>
        <origin>$SWA_URL</origin>
        <origin>http://localhost:4200</origin>
      </allowed-origins>
      <allowed-methods><method>GET</method><method>POST</method><method>PUT</method><method>PATCH</method><method>DELETE</method><method>OPTIONS</method></allowed-methods>
      <allowed-headers><header>authorization</header><header>content-type</header><header>x-correlation-id</header></allowed-headers>
    </cors>
    <validate-jwt header-name="Authorization" require-scheme="Bearer" failed-validation-httpcode="401" failed-validation-error-message="Token ausente o invalido">
      <openid-config url="https://$TENANT_SUB.ciamlogin.com/$TENANT/v2.0/.well-known/openid-configuration" />
      <audiences>
        <audience>$CLIENT</audience>
        <audience>api://$CLIENT</audience>
      </audiences>
      <issuers>
        <issuer>https://$TENANT.ciamlogin.com/$TENANT/v2.0</issuer>
      </issuers>
    </validate-jwt>
  </inbound>
  <backend><base /></backend>
  <outbound><base /></outbound>
  <on-error><base /></on-error>
</policies>
XML
)
SUBS=$(az account show --query id -o tsv)
BODY=$(python3 -c 'import json,sys; print(json.dumps({"properties":{"format":"rawxml","value":sys.stdin.read()}}))' <<< "$POLICY")
az rest --method put \
  --url "https://management.azure.com/subscriptions/$SUBS/resourceGroups/$RG/providers/Microsoft.ApiManagement/service/$APIM/apis/barriodigital/policies/policy?api-version=2022-08-01" \
  --body "$BODY" -o none

GW=$(az apim show -g "$RG" -n "$APIM" --query gatewayUrl -o tsv)
API_URL="$GW/bd"
grep -q '^API_URL=' "$OUT" || echo "API_URL=$API_URL" >> "$OUT"
grep -q '^APIM=' "$OUT" || echo "APIM=$APIM" >> "$OUT"
echo
echo "================ LISTO: API Management ================"
echo "URL del API Manager (apiBaseUrl del frontend): $API_URL"
echo "Prueba sin token (debe dar 401):  curl -i $API_URL/api/catalog"
