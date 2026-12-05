#!/usr/bin/env bash
# PASO 4 · API Manager: Amazon API Gateway (HTTP API) con autorizador JWT de Cognito -> BFF en la EC2
# Ejecutar en AWS CloudShell DESPUÉS de levantar el backend en la EC2:   bash 03-api-gateway.sh
set -euo pipefail
OUT="$HOME/barriodigital-aws.env"
source "$OUT"

echo "== API HTTP con CORS para el frontend =="
API_ID=$(aws apigatewayv2 create-api --region "$REGION" --name barriodigital-api --protocol-type HTTP \
  --cors-configuration "{\"AllowOrigins\":[\"$FRONT_URL\",\"http://localhost:4200\"],\"AllowMethods\":[\"GET\",\"POST\",\"PUT\",\"PATCH\",\"DELETE\",\"OPTIONS\"],\"AllowHeaders\":[\"authorization\",\"content-type\",\"x-correlation-id\"],\"MaxAge\":300}" \
  --query ApiId --output text)

echo "== Autorizador JWT (valida el token de Cognito ANTES de llegar al backend) =="
AUTH_ID=$(aws apigatewayv2 create-authorizer --region "$REGION" --api-id "$API_ID" --name cognito-jwt \
  --authorizer-type JWT --identity-source '$request.header.Authorization' \
  --jwt-configuration "{\"Audience\":[\"$CLIENT_ID\"],\"Issuer\":\"$ISSUER\"}" --query AuthorizerId --output text)

echo "== Integración: proxy HTTP hacia el BFF en la EC2 =="
INTEG_ID=$(aws apigatewayv2 create-integration --region "$REGION" --api-id "$API_ID" \
  --integration-type HTTP_PROXY --integration-method ANY \
  --integration-uri "http://$EC2_DNS:8090/api/{proxy}" --payload-format-version 1.0 \
  --query IntegrationId --output text)

echo "== Ruta protegida: ANY /api/{proxy+} =="
aws apigatewayv2 create-route --region "$REGION" --api-id "$API_ID" --route-key 'ANY /api/{proxy+}' \
  --target "integrations/$INTEG_ID" --authorization-type JWT --authorizer-id "$AUTH_ID" >/dev/null

echo "== Stage \$default con despliegue automático =="
aws apigatewayv2 create-stage --region "$REGION" --api-id "$API_ID" --stage-name '$default' --auto-deploy >/dev/null

API_URL=$(aws apigatewayv2 get-api --region "$REGION" --api-id "$API_ID" --query ApiEndpoint --output text)
echo "API_ID=$API_ID" >> "$OUT"
echo "API_URL=$API_URL" >> "$OUT"
echo
echo "================ LISTO: API Gateway ================"
echo "URL del API Manager (apiBaseUrl del frontend): $API_URL"
echo "Prueba sin token (debe dar 401):  curl -i $API_URL/api/catalog"
